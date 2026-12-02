package ecms.modules.participation.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.time;

import ecms.modules.participation.application.ports.repositories.WaitlistRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcWaitlists implements WaitlistRepository {
  private final JdbcTemplate jdbc;

  public JdbcWaitlists(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean contains(UUID eventId, UUID sessionId, UUID attendeeId) {
    return jdbc.queryForObject(
        """
select exists(select 1 from waitlist_entries where event_id=? and attendee_id=? and session_id is not distinct from ?::uuid)
""",
        Boolean.class,
        eventId,
        attendeeId,
        sessionId);
  }

  public void join(UUID eventId, UUID sessionId, UUID attendeeId, Instant now) {
    jdbc.update(
        "insert into waitlist_entries(event_id,session_id,attendee_id,joined_at) values(?,?,?,?) on"
            + " conflict do nothing",
        eventId,
        sessionId,
        attendeeId,
        time(now));
  }

  public void leave(UUID eventId, UUID sessionId, UUID attendeeId) {
    jdbc.update(
        "delete from waitlist_entries where event_id=? and attendee_id=? and session_id is not"
            + " distinct from ?::uuid",
        eventId,
        attendeeId,
        sessionId);
  }

  public void clearForAttendee(UUID eventId, UUID attendeeId) {
    jdbc.update(
        "delete from waitlist_entries where event_id=? and attendee_id=?", eventId, attendeeId);
  }
}
