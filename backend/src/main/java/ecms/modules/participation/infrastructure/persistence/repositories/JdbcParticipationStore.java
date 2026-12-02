package ecms.modules.participation.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.*;

import ecms.modules.participation.application.model.EventScheduleConflict;
import ecms.modules.participation.application.ports.repositories.ParticipationStore;
import ecms.modules.participation.domain.entities.Registration;
import ecms.modules.participation.domain.entities.Reservation;
import ecms.shared.BusinessFailure;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.*;

public final class JdbcParticipationStore implements ParticipationStore {
  private final JdbcTemplate jdbc;

  public JdbcParticipationStore(JdbcTemplate j) {
    jdbc = j;
  }

  private final RowMapper<Registration> registrations =
      (r, n) ->
          new Registration(
              uuid(r, "id"),
              uuid(r, "event_id"),
              uuid(r, "attendee_id"),
              r.getString("code"),
              r.getString("status"),
              instant(r, "registered_at"),
              instant(r, "cancelled_at"));
  private final RowMapper<Reservation> reservations =
      (r, n) ->
          new Reservation(
              uuid(r, "id"),
              uuid(r, "event_id"),
              uuid(r, "registration_id"),
              uuid(r, "session_id"),
              r.getString("status"),
              instant(r, "reserved_at"),
              instant(r, "cancelled_at"));
  private final RowMapper<Attendance> attendance =
      (r, n) -> new Attendance(instant(r, "checked_in_at"), uuid(r, "staff_id"));

  public Registration registration(UUID id) {
    return jdbc.query("select * from event_registrations where id=?", registrations, id).stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Registration parent(UUID eid, UUID user) {
    return jdbc
        .query(
            "select * from event_registrations where event_id=? and attendee_id=? and"
                + " status='CONFIRMED'",
            registrations,
            eid,
            user)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public Registration byCode(UUID eid, String code) {
    return jdbc
        .query(
            "select * from event_registrations where event_id=? and code=? and status='CONFIRMED'",
            registrations,
            eid,
            code)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public Reservation reservation(UUID id) {
    return jdbc.query("select * from session_reservations where id=?", reservations, id).stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Reservation booking(UUID rid, UUID sid) {
    return jdbc
        .query(
            "select * from session_reservations where registration_id=? and session_id=? and"
                + " status='CONFIRMED'",
            reservations,
            rid,
            sid)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public int registrations(UUID e) {
    return jdbc.queryForObject(
        "select count(*) from event_registrations where event_id=? and status='CONFIRMED'",
        Integer.class,
        e);
  }

  public int reservations(UUID s) {
    return jdbc.queryForObject(
        "select count(*) from session_reservations where session_id=? and status='CONFIRMED'",
        Integer.class,
        s);
  }

  public boolean history(UUID s) {
    return jdbc.queryForObject(
        "select exists(select 1 from session_reservations where session_id=?)", Boolean.class, s);
  }

  public List<EventScheduleConflict> overlappingEvents(
      UUID attendeeId, UUID eventId, Instant start, Instant end) {
    return jdbc.query(
        """
        select e.id,e.title,e.starts_at,e.ends_at,e.timezone
        from event_registrations p join events e on e.id=p.event_id
        where p.attendee_id=? and p.status='CONFIRMED' and e.id<>? and e.status<>'CANCELLED'
          and e.starts_at<? and ?<e.ends_at
        order by e.starts_at,e.id
        """,
        (r, n) ->
            new EventScheduleConflict(
                uuid(r, "id"),
                r.getString("title"),
                instant(r, "starts_at"),
                instant(r, "ends_at"),
                r.getString("timezone")),
        attendeeId,
        eventId,
        time(end),
        time(start));
  }

  public boolean overlaps(UUID attendeeId, Instant start, Instant end) {
    return jdbc.queryForObject(
        """
        select exists(
          select 1 from event_registrations p
          join session_reservations r on r.registration_id=p.id
          join sessions s on s.id=r.session_id
          where p.attendee_id=? and p.status='CONFIRMED'
            and r.status='CONFIRMED' and s.status='SCHEDULED'
            and s.starts_at<? and ?<s.ends_at)
        """,
        Boolean.class,
        attendeeId,
        time(end),
        time(start));
  }

  public boolean insertIfCodeAvailable(Registration r) {
    return jdbc.update(
            """
insert into event_registrations(id,event_id,attendee_id,code,status,registered_at,cancelled_at)
values(?,?,?,?,?,?,null) on conflict(code) do nothing
""",
            r.id(),
            r.eventId(),
            r.attendeeId(),
            r.code(),
            r.status().name(),
            time(r.registeredAt()))
        == 1;
  }

  public void save(Registration r) {
    jdbc.update(
        """
insert into event_registrations values(?,?,?,?,?,?,?) on conflict(id) do update set status=excluded.status,cancelled_at=excluded.cancelled_at
""",
        r.id(),
        r.eventId(),
        r.attendeeId(),
        r.code(),
        r.status().name(),
        time(r.registeredAt()),
        time(r.cancelledAt()));
  }

  public void save(Reservation r) {
    jdbc.update(
        """
insert into session_reservations values(?,?,?,?,?,?,?) on conflict(id) do update set status=excluded.status,cancelled_at=excluded.cancelled_at
""",
        r.id(),
        r.eventId(),
        r.registrationId(),
        r.sessionId(),
        r.status().name(),
        time(r.reservedAt()),
        time(r.cancelledAt()));
  }

  public Attendance eventAttendance(UUID id) {
    return jdbc
        .query("select * from event_attendance where registration_id=?", attendance, id)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public Attendance sessionAttendance(UUID id) {
    return jdbc
        .query("select * from session_attendance where reservation_id=?", attendance, id)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public String attendeeName(UUID id) {
    return jdbc.queryForObject(
        "select u.display_name from users u join event_registrations r on r.attendee_id=u.id where"
            + " r.id=?",
        String.class,
        id);
  }

  public void eventCheckIn(UUID rid, UUID staff, Instant now) {
    jdbc.update("insert into event_attendance values(?,?,?)", rid, staff, time(now));
  }

  public void sessionCheckIn(UUID rid, UUID staff, Instant now) {
    jdbc.update("insert into session_attendance values(?,?,?)", rid, staff, time(now));
  }

  public void cancelChildren(UUID rid, Instant now) {
    jdbc.update(
        """
delete from waitlist_entries w using event_registrations r
where r.id=? and r.event_id=w.event_id and r.attendee_id=w.attendee_id and w.session_id is not null
""",
        rid);
    jdbc.update(
        "update session_reservations set status='CANCELLED',cancelled_at=? where registration_id=?"
            + " and status='CONFIRMED'",
        time(now),
        rid);
  }

  public void cancelEvent(UUID eid, Instant now) {
    jdbc.update("delete from waitlist_entries where event_id=?", eid);
    jdbc.update(
        "update session_reservations set status='CANCELLED',cancelled_at=? where event_id=? and"
            + " status='CONFIRMED'",
        time(now),
        eid);
    jdbc.update(
        "update event_registrations set status='CANCELLED',cancelled_at=? where event_id=? and"
            + " status='CONFIRMED'",
        time(now),
        eid);
  }

  public void cancelSession(UUID sid, Instant now) {
    jdbc.update("delete from waitlist_entries where session_id=?", sid);
    jdbc.update(
        "update session_reservations set status='CANCELLED',cancelled_at=? where session_id=? and"
            + " status='CONFIRMED'",
        time(now),
        sid);
  }

  public boolean activeReferences(UUID u) {
    return jdbc.queryForObject(
        "select exists(select 1 from event_registrations r join events e on e.id=r.event_id where"
            + " r.attendee_id=? and r.status='CONFIRMED' and e.status in ('PUBLISHED','ONGOING'))",
        Boolean.class,
        u);
  }
}
