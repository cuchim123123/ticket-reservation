package ecms.modules.participation.infrastructure.persistence.dao;

import static ecms.infrastructure.Sql.instant;
import static ecms.infrastructure.Sql.time;
import static ecms.infrastructure.Sql.uuid;

import ecms.infrastructure.ProjectionSql;
import ecms.modules.participation.application.ports.dao.WaitlistDao;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.Principal;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcWaitlistDao implements WaitlistDao {
  // A signup stays visible if a place opens, until the member joins, leaves, or eligibility ends.
  private static final String ACTIVE_ENTRIES =
      """
select w.event_id,w.session_id,w.attendee_id,w.joined_at,e.title as event_title,s.title as session_title,
          coalesce(s.starts_at,e.starts_at) as starts_at, coalesce(s.ends_at,e.ends_at) as ends_at,e.timezone,e.type,
          (select c.revision from event_covers c where c.event_id=e.id) as cover_key,
          (select string_agg(distinct v.name, ' · ' order by v.name)
           from sessions ps join rooms r on r.id=ps.room_id join venues v on v.id=r.venue_id
           where ps.event_id=e.id and ps.status='SCHEDULED' and (s.id is null or ps.id=s.id)) as venue
from waitlist_entries w join events e on e.id=w.event_id
left join sessions s on s.id=w.session_id
join users u on u.id=w.attendee_id and u.active and u.role_code='ATTENDEE'
cross join (select ?::timestamptz at_time) clock
where (w.session_id is null and e.status='PUBLISHED'
    and e.registration_opens_at<=clock.at_time and clock.at_time<e.registration_closes_at)
 or (s.id is not null and s.status='SCHEDULED' and e.status in ('PUBLISHED','ONGOING')
    and s.reservation_opens_at<=clock.at_time and clock.at_time<s.reservation_closes_at
    and exists(select 1 from event_registrations r where r.event_id=w.event_id and r.attendee_id=w.attendee_id and r.status='CONFIRMED'))
""";
  private final JdbcTemplate jdbc;
  private final ProjectionSql sql;

  public JdbcWaitlistDao(ProjectionSql sql) {
    this.sql = sql;
    this.jdbc = sql.jdbc();
  }

  public List<WaitlistEntryView> personalEntries(UUID attendeeId, Instant now) {
    return jdbc.query(
        "select * from ("
            + ACTIVE_ENTRIES
            + ") active where attendee_id=? order by joined_at desc,event_id,session_id",
        (r, i) ->
            new WaitlistEntryView(
                uuid(r, "event_id"),
                uuid(r, "session_id"),
                r.getString("event_title"),
                r.getString("session_title"),
                instant(r, "joined_at"),
                instant(r, "starts_at"),
                instant(r, "ends_at"),
                r.getString("timezone"),
                r.getString("venue"),
                r.getString("type"),
                uuid(r, "cover_key")),
        time(now),
        attendeeId);
  }

  public List<WaitlistCountView> organizerCounts(Principal actor, UUID eventId, Instant now) {
    return sql.scoped(
        actor,
        Set.of("ORGANIZER"),
        () -> {
          sql.one("select id from events where id=? and organizer_id=?", eventId, actor.id());
          return jdbc.query(
              "select session_id,count(*) as count from ("
                  + ACTIVE_ENTRIES
                  + ") active where event_id=? group by session_id order by session_id nulls first",
              (r, i) -> new WaitlistCountView(uuid(r, "session_id"), r.getInt("count")),
              time(now),
              eventId);
        });
  }
}
