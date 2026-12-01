package ecms.participation.adapter.jdbc;

import static ecms.shared.BusinessFailure.*;

import ecms.infrastructure.ProjectionSql;
import ecms.participation.application.ParticipationRead;
import ecms.participation.domain.CancellationEligibility;
import ecms.shared.*;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public final class JdbcParticipationRead implements ParticipationRead {
  private final ProjectionSql sql;
  private final TransactionRunner tx;
  private final Clock clock;

  public JdbcParticipationRead(ProjectionSql s, TransactionRunner t, Clock clock) {
    sql = s;
    tx = t;
    this.clock = clock;
  }

  private String operator(Principal p, UUID eid, boolean ownerOnly) {
    String role = sql.role(p, ownerOnly ? Set.of("ORGANIZER") : Set.of("ORGANIZER", "STAFF"));
    sql.one(
        "select id from events e where id=? and "
            + (role.equals("ORGANIZER")
                ? "organizer_id=?"
                : "exists(select 1 from event_staff_assignments a where a.event_id=e.id and"
                    + " a.user_id=?)"),
        eid,
        p.id());
    return role;
  }

  private String registrationSql(String predicate) {
    return """
select r.*,u.display_name,u.email,a.checked_in_at,a.staff_id,(a.registration_id is not null) as attended
from event_registrations r join users u on u.id=r.attendee_id left join event_attendance a on a.registration_id=r.id where
"""
        + predicate;
  }

  private String reservationSql(String predicate) {
    return """
select r.*,s.title as session_title,s.starts_at as session_starts_at,p.attendee_id,a.checked_in_at,a.staff_id,(a.reservation_id is not null) as attended,u.display_name,u.email
from session_reservations r join sessions s on s.id=r.session_id join event_registrations p on p.id=r.registration_id
join users u on u.id=p.attendee_id left join session_attendance a on a.reservation_id=r.id where
"""
        + predicate;
  }

  private void attendance(Map<String, Object> row) {
    var at = row.remove("checkedInAt");
    var staff = row.remove("staffId");
    row.remove("attended");
    row.put("attendance", at == null ? null : Map.of("checkedInAt", at, "staffId", staff));
  }

  private void registrationRow(
      Map<String, Object> r, boolean identity, boolean code, boolean detail) {
    attendance(r);
    if (!code || r.get("status").equals("CANCELLED")) r.put("code", null);
    if (!identity) {
      r.remove("displayName");
      r.remove("email");
    }
    if (detail) {
      var event = sql.one("select * from events where id=?", r.get("eventId"));
      r.put("event", event);
      boolean canCancel =
          r.get("status").equals("CANCELLED")
              || CancellationEligibility.registration(
                  (String) event.get("status"),
                  (Instant) event.get("cancellationDeadline"),
                  r.get("attendance") != null,
                  clock.instant());
      r.put("allowedActions", List.of(cancelAction("cancelRegistration", canCancel)));
    }
  }

  private void reservationRow(Map<String, Object> r, boolean detail, UUID viewer) {
    attendance(r);
    r.remove("displayName");
    r.remove("email");
    boolean owner = Objects.equals(r.remove("attendeeId"), viewer);
    var start = (Instant) r.remove("sessionStartsAt");
    if (detail)
      r.put(
          "allowedActions",
          owner
              ? List.of(
                  cancelAction(
                      "cancelReservation",
                      r.get("status").equals("CANCELLED")
                          || CancellationEligibility.reservation(
                              start, r.get("attendance") != null, clock.instant())))
              : List.of());
    else r.remove("sessionTitle");
  }

  private Map<String, Object> cancelAction(String name, boolean enabled) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("action", name);
    result.put("enabled", enabled);
    result.put("reasonCode", enabled ? null : "CANCELLATION_CLOSED");
    return result;
  }

  private List<Map<String, Object>> publicHistorySessions(UUID user) {
    var rows =
        sql.rows(
            """
select s.*,s.admission_mode as mode from sessions s where s.public_at is not null and exists
(select 1 from event_registrations r where r.event_id=s.event_id and r.attendee_id=?) order by s.starts_at,s.room_id,s.id
""",
            user);
    for (var s : rows) {
      s.remove("admissionMode");
      s.put(
          "speakerIds",
          sql
              .rows("select speaker_id from session_speakers where session_id=?", s.get("id"))
              .stream()
              .map(x -> x.get("speakerId"))
              .toList());
    }
    return rows;
  }

  public Map<String, Object> personal(Principal p) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var regs =
              sql.rows(
                  registrationSql("r.attendee_id=?") + " order by r.registered_at desc,r.id",
                  p.id());
          regs.forEach(r -> registrationRow(r, false, true, true));
          var res =
              sql.rows(
                  reservationSql("p.attendee_id=?") + " order by r.reserved_at desc,r.id", p.id());
          res.forEach(r -> reservationRow(r, true, p.id()));
          return Map.of(
              "registrations",
              regs,
              "reservations",
              res,
              "bookmarks",
              sql.rows(
                  """
select b.registration_id,b.session_id,b.event_id from agenda_items b join event_registrations r on r.id=b.registration_id
where r.attendee_id=? and r.status='CONFIRMED'
""",
                  p.id()),
              "events",
              sql.rows(
                  "select e.* from events e where exists(select 1 from event_registrations r where"
                      + " r.event_id=e.id and r.attendee_id=?)",
                  p.id()),
              "sessions",
              publicHistorySessions(p.id()),
              "rooms",
              sql.rows(
                  """
select r.* from rooms r where exists(select 1 from sessions s join event_registrations x on x.event_id=s.event_id where s.room_id=r.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()),
              "venues",
              sql.rows(
                  """
select v.* from venues v where exists(select 1 from rooms r join sessions s on s.room_id=r.id join event_registrations x on x.event_id=s.event_id where r.venue_id=v.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()),
              "speakers",
              sql.rows(
                  """
select q.id,q.name,q.bio,q.active from speakers q where exists(select 1 from session_speakers z join sessions s on s.id=z.session_id join event_registrations x on x.event_id=s.event_id where z.speaker_id=q.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()));
        });
  }

  public Page<Map<String, Object>> registrations(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var page =
              sql.page(
                  registrationSql("r.attendee_id=?"),
                  List.of(p.id()),
                  o,
                  Map.of("-registeredAt", "registered_at desc"),
                  Map.of("status", "status", "eventId", "event_id"),
                  List.of());
          page.items().forEach(r -> registrationRow(r, false, true, true));
          return page;
        });
  }

  public Map<String, Object> registration(Principal p, UUID rid) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var r = sql.one(registrationSql("r.id=? and r.attendee_id=?"), rid, p.id());
          registrationRow(r, false, true, true);
          return r;
        });
  }

  public Page<Map<String, Object>> reservations(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var page =
              sql.page(
                  reservationSql("p.attendee_id=?"),
                  List.of(p.id()),
                  o,
                  Map.of("-reservedAt", "reserved_at desc"),
                  Map.of(
                      "status",
                      "status",
                      "eventId",
                      "event_id",
                      "registrationId",
                      "registration_id"),
                  List.of());
          page.items().forEach(r -> reservationRow(r, true, p.id()));
          return page;
        });
  }

  private List<Map<String, Object>> eventSessions(UUID eid) {
    var rows =
        sql.rows(
            "select *,admission_mode as mode from sessions where event_id=? and status<>'DRAFT'"
                + " order by starts_at,id",
            eid);
    for (var s : rows) {
      s.remove("admissionMode");
      s.put(
          "speakerIds",
          sql
              .rows("select speaker_id from session_speakers where session_id=?", s.get("id"))
              .stream()
              .map(x -> x.get("speakerId"))
              .toList());
    }
    return rows;
  }

  public Map<String, Object> participants(Principal p, UUID eid) {
    return tx.read(
        () -> {
          var role = operator(p, eid, false);
          var regs =
              sql.rows(
                  registrationSql("r.event_id=?") + " order by r.registered_at desc,r.id", eid);
          regs.forEach(r -> registrationRow(r, true, role.equals("STAFF"), false));
          var res = sql.rows(reservationSql("r.event_id=?"), eid);
          res.forEach(r -> reservationRow(r, false, p.id()));
          return Map.of("registrations", regs, "reservations", res, "sessions", eventSessions(eid));
        });
  }

  public Page<Map<String, Object>> participantRegistrations(Principal p, UUID eid, ReadOptions o) {
    return tx.read(
        () -> {
          var role = operator(p, eid, false);
          var page =
              sql.page(
                  registrationSql("r.event_id=?"),
                  List.of(eid),
                  o,
                  Map.of("-registeredAt", "registered_at desc", "displayName", "display_name"),
                  Map.of("status", "status", "attended", "attended"),
                  List.of("display_name", "email"));
          page.items().forEach(r -> registrationRow(r, true, role.equals("STAFF"), false));
          return page;
        });
  }

  public Page<Map<String, Object>> participantReservations(
      Principal p, UUID eid, UUID sid, ReadOptions o) {
    return tx.read(
        () -> {
          operator(p, eid, false);
          sql.one("select id from sessions where id=? and event_id=?", sid, eid);
          var page =
              sql.page(
                  reservationSql("r.event_id=? and r.session_id=?"),
                  List.of(eid, sid),
                  o,
                  Map.of("-reservedAt", "reserved_at desc"),
                  Map.of("status", "status", "attended", "attended"),
                  List.of("display_name", "email"));
          page.items().forEach(r -> reservationRow(r, true, p.id()));
          return page;
        });
  }

  private Map<String, Object> counts(
      String table, String attendance, String key, String column, UUID parent) {
    var row =
        sql.one(
            "select count(*) filter(where r.status='CONFIRMED') as confirmed,count(*) filter(where"
                + " r.status='CANCELLED') as cancelled,count(a."
                + key
                + ") as checked_in from "
                + table
                + " r left join "
                + attendance
                + " a on a."
                + key
                + "=r.id where r."
                + column
                + "=?",
            parent);
    long confirmed = ((Number) row.get("confirmed")).longValue(),
        checked = ((Number) row.get("checkedIn")).longValue();
    row.put("rate", confirmed == 0 ? null : (double) checked / confirmed);
    return row;
  }

  public Map<String, Object> report(Principal p, UUID eid) {
    return tx.read(
        () -> {
          operator(p, eid, true);
          var result =
              counts("event_registrations", "event_attendance", "registration_id", "event_id", eid);
          result.put("eventId", eid);
          result.put(
              "sessions",
              eventSessions(eid).stream()
                  .map(
                      s -> {
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("session", s);
                        r.put("capacity", s.get("capacity"));
                        r.put("mode", s.get("mode"));
                        r.put(
                            "counts",
                            s.get("mode").equals("OPEN")
                                ? null
                                : counts(
                                    "session_reservations",
                                    "session_attendance",
                                    "reservation_id",
                                    "session_id",
                                    (UUID) s.get("id")));
                        return r;
                      })
                  .toList());
          return result;
        });
  }

  public Page<Map<String, Object>> notices(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var page =
              sql.page(
                  "select *,read_at is null as unread from notifications where user_id=?",
                  List.of(p.id()),
                  o,
                  Map.of("-createdAt", "created_at desc"),
                  Map.of("unread", "unread"),
                  List.of());
          page.items().forEach(n -> n.remove("unread"));
          return page;
        });
  }

  public Page<Map<String, Object>> agenda(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var page =
              sql.page(
                  """
select s.id,s.event_id,s.starts_at,s.room_id,
exists(select 1 from session_reservations x where x.session_id=s.id and x.registration_id=r.id and x.status='CONFIRMED') as reserved,
exists(select 1 from agenda_items b where b.session_id=s.id and b.registration_id=r.id) as bookmarked
from sessions s join event_registrations r on r.event_id=s.event_id and r.status='CONFIRMED' where r.attendee_id=?
and (exists(select 1 from session_reservations x where x.session_id=s.id and x.registration_id=r.id and x.status='CONFIRMED')
or exists(select 1 from agenda_items b where b.session_id=s.id and b.registration_id=r.id))
""",
                  List.of(p.id()),
                  o,
                  Map.of("startsAt", "starts_at,room_id"),
                  Map.of("eventId", "event_id"),
                  List.of());
          var sessions = publicHistorySessions(p.id());
          var items =
              page.items().stream()
                  .map(
                      r -> {
                        var s =
                            sessions.stream()
                                .filter(x -> x.get("id").equals(r.get("id")))
                                .findFirst()
                                .orElseThrow();
                        return Map.<String, Object>of(
                            "eventId",
                            r.get("eventId"),
                            "session",
                            s,
                            "reserved",
                            r.get("reserved"),
                            "bookmarked",
                            r.get("bookmarked"),
                            "available",
                            s.get("status").equals("SCHEDULED"));
                      })
                  .toList();
          return new Page<>(items, page.page(), page.pageSize(), page.total());
        });
  }
}
