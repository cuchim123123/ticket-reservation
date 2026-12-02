package ecms.modules.planning.infrastructure.persistence.dao;

import static ecms.infrastructure.Sql.*;

import ecms.infrastructure.ProjectionSql;
import ecms.modules.planning.application.ports.dao.OrganizerCalendarDao;
import ecms.modules.planning.application.readmodel.CalendarEntry;
import ecms.shared.Principal;
import java.time.Instant;
import java.util.*;

public final class JdbcOrganizerCalendarDao implements OrganizerCalendarDao {
  private final ProjectionSql sql;

  public JdbcOrganizerCalendarDao(ProjectionSql sql) {
    this.sql = sql;
  }

  public List<CalendarEntry> entries(Principal actor, Instant from, Instant to) {
    return sql.scoped(
        actor,
        Set.of("ORGANIZER"),
        () ->
            sql.jdbc()
                .query(
                    """
with owned as (
  select id,title,status,timezone,starts_at,ends_at from events
  where organizer_id=? and starts_at<? and ends_at>?
), programme as (
  select s.id,s.event_id,s.title,s.status,s.starts_at,s.ends_at,r.name as room,v.name as venue
  from sessions s join owned e on e.id=s.event_id
  join rooms r on r.id=s.room_id join venues v on v.id=r.venue_id
)
select e.id as event_id, null::uuid as session_id,e.title as event_title,e.title,e.status,e.starts_at,e.ends_at,e.timezone,
  (select string_agg(distinct p.venue, ' · ' order by p.venue) from programme p where p.event_id=e.id and p.status='SCHEDULED') as venue,
  null::text as room
from owned e
union all
select e.id,p.id,e.title,p.title,p.status,p.starts_at,p.ends_at,e.timezone,p.venue,p.room
from programme p join owned e on p.event_id=e.id where p.starts_at<? and p.ends_at>?
order by starts_at,event_id,session_id nulls first
""",
                    (r, i) ->
                        new CalendarEntry(
                            uuid(r, "event_id"),
                            uuid(r, "session_id"),
                            r.getString("event_title"),
                            r.getString("title"),
                            r.getString("status"),
                            instant(r, "starts_at"),
                            instant(r, "ends_at"),
                            r.getString("timezone"),
                            r.getString("venue"),
                            r.getString("room")),
                    actor.id(),
                    time(to),
                    time(from),
                    time(to),
                    time(from)));
  }
}
