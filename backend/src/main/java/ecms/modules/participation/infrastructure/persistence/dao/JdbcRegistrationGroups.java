package ecms.modules.participation.infrastructure.persistence.dao;

import static ecms.infrastructure.Sql.time;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.infrastructure.ProjectionSql;
import ecms.modules.participation.application.ports.dao.RegistrationGroupsDao;
import ecms.modules.participation.application.readmodel.RegistrationGroup;
import ecms.shared.*;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRegistrationGroups implements RegistrationGroupsDao {
  private static final String RECORDS =
      """
with criteria as (select ?::uuid as user_id, ?::timestamptz as now, ?::boolean as history),
regs as (
  select r.*, (r.status = 'CONFIRMED' and e.status in ('PUBLISHED','ONGOING') and e.ends_at > c.now) as current,
         coalesce(r.cancelled_at, case when e.ends_at <= c.now then e.ends_at end, r.registered_at) as activity_at
  from event_registrations r join events e on e.id=r.event_id cross join criteria c where r.attendee_id=c.user_id
), bookings as (
  select b.*, s.title,s.starts_at,s.ends_at,room.name as room,
         (r.current and b.status='CONFIRMED' and s.status='SCHEDULED' and s.ends_at > c.now) as current,
         coalesce(b.cancelled_at, case when s.ends_at <= c.now then s.ends_at end, b.reserved_at) as activity_at
  from regs r join session_reservations b on b.registration_id=r.id join sessions s on s.id=b.session_id
       left join rooms room on room.id=s.room_id cross join criteria c
), selected_regs as (select r.* from regs r cross join criteria c where r.current <> c.history),
selected_bookings as (select b.* from bookings b cross join criteria c where b.current <> c.history),
grouped as (select event_id,max(activity_at) as activity_at from (
    select event_id, activity_at from selected_regs union all select event_id,activity_at from selected_bookings
  ) records group by event_id)
""";
  private final ProjectionSql sql;
  private final ObjectMapper mapper;

  public JdbcRegistrationGroups(ProjectionSql sql, ObjectMapper mapper) {
    this.sql = sql;
    this.mapper = mapper;
  }

  public Page<RegistrationGroup> groups(
      Principal actor, boolean history, ReadOptions options, Instant now) {
    return sql.scoped(
        actor,
        Set.of("ATTENDEE"),
        () -> {
          long total =
              sql.jdbc()
                  .queryForObject(
                      RECORDS + " select count(*) from grouped",
                      Long.class,
                      actor.id(),
                      time(now),
                      history);
          String order = history ? "g.activity_at desc,e.id" : "e.starts_at,e.id";
          var items =
              sql.jdbc()
                  .query(
                      RECORDS
                          + """
select jsonb_build_object(
    'id',e.id,'title',e.title,'timezone',e.timezone,'startsAt',e.starts_at,'type',e.type,
    'coverKey',(select revision from event_covers where event_id=e.id),
    'venues',array(select distinct v.name from sessions s join rooms r on r.id=s.room_id join venues v on v.id=r.venue_id where s.event_id=e.id order by v.name),
    'registrations',coalesce((select jsonb_agg(jsonb_build_object(
       'id',r.id,'status',r.status,'registeredAt',r.registered_at,'cancelledAt',r.cancelled_at,
       'attended',exists(select 1 from event_attendance a where a.registration_id=r.id)) order by r.registered_at desc, r.id)
       from selected_regs r where r.event_id=e.id), '[]'::jsonb),
    'reservations',coalesce((select jsonb_agg(jsonb_build_object(
       'id',b.id,'registrationId',b.registration_id,'sessionId',b.session_id,'title',b.title,'room',b.room,
       'status',b.status,'startsAt',b.starts_at,'endsAt',b.ends_at,
       'attended',exists(select 1 from session_attendance a where a.reservation_id=b.id)) order by b.starts_at,b.id)
       from selected_bookings b where b.event_id=e.id),'[]'::jsonb))::text
from grouped g join events e on e.id=g.event_id order by
"""
                          + " "
                          + order
                          + " limit ? offset ?",
                      (row, index) -> {
                        try {
                          return mapper.readValue(row.getString(1), RegistrationGroup.class);
                        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                          throw new SQLException("Invalid registration group", e);
                        }
                      },
                      actor.id(),
                      time(now),
                      history,
                      options.pageSize(),
                      (long) options.page() * options.pageSize());
          return new Page<>(items, options.page(), options.pageSize(), total);
        });
  }
}
