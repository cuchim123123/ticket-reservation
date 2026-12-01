package ecms.planning.adapter.jdbc;

import ecms.infrastructure.ProjectionSql;
import ecms.planning.application.PlanningRead;
import ecms.planning.domain.EventAvailability;
import ecms.shared.*;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public final class JdbcPlanningRead implements PlanningRead {
  private final ProjectionSql sql;
  private final TransactionRunner tx;
  private final Clock clock;

  public JdbcPlanningRead(ProjectionSql s, TransactionRunner t, Clock clock) {
    sql = s;
    tx = t;
    this.clock = clock;
  }

  private record Scope(String predicate, List<Object> arguments) {}

  private Scope scope(Principal p, String audience) {
    return switch (audience) {
      case "owner" -> {
        sql.role(p, Set.of("ORGANIZER"));
        yield new Scope("organizer_id=?", List.of(p.id()));
      }
      case "desk" -> {
        sql.role(p, Set.of("STAFF"));
        yield new Scope(
            "exists(select 1 from event_staff_assignments a where a.event_id=e.id and a.user_id=?)",
            List.of(p.id()));
      }
      default -> new Scope("status in ('PUBLISHED','ONGOING','COMPLETED')", List.of());
    };
  }

  private Map<String, Object> event(Principal p, String audience, UUID eid) {
    var scope = scope(p, audience);
    var arguments = new ArrayList<Object>();
    arguments.add(eid);
    arguments.addAll(scope.arguments());
    return sql.one(
        "select e.* from events e where e.id=? and " + scope.predicate(), arguments.toArray());
  }

  public Page<Map<String, Object>> events(Principal p, String audience, ReadOptions o) {
    return tx.read(
        () -> {
          var scope = scope(p, audience);
          var page =
              sql.page(
                  "select e.* from events e where " + scope.predicate(),
                  scope.arguments(),
                  o,
                  Map.of("startsAt", "starts_at", "-startsAt", "starts_at desc", "title", "title"),
                  Map.of("status", "status", "type", "type"),
                  List.of("title"));
          return new Page<>(
              page.items().stream().map(e -> summary(e)).toList(),
              page.page(),
              page.pageSize(),
              page.total());
        });
  }

  public Map<String, Object> summary(Map<String, Object> event) {
    UUID id = (UUID) event.get("id");
    return Map.of(
        "event",
        event,
        "confirmed",
        confirmed(id),
        "venues",
        sql
            .rows(
                """
select distinct v.name from sessions s join rooms r on r.id=s.room_id join venues v on v.id=r.venue_id
where s.event_id=? and s.status='SCHEDULED' order by v.name
""",
                id)
            .stream()
            .map(v -> v.get("name"))
            .toList());
  }

  private int confirmed(UUID eid) {
    return sql.jdbc()
        .queryForObject(
            "select count(*) from event_registrations where event_id=? and status='CONFIRMED'",
            Integer.class,
            eid);
  }

  public List<Map<String, Object>> sessionRows(UUID eid, boolean privateView) {
    var rows =
        sql.rows(
            "select s.*,s.admission_mode as mode from sessions s where event_id=?"
                + (privateView ? "" : " and status='SCHEDULED'")
                + " order by starts_at nulls last,room_id,id",
            eid);
    rows.forEach(this::decorateSession);
    return rows;
  }

  public void decorateSession(Map<String, Object> s) {
    s.remove("admissionMode");
    s.put(
        "speakerIds",
        sql
            .rows(
                "select speaker_id from session_speakers where session_id=? order by speaker_id",
                s.get("id"))
            .stream()
            .map(r -> r.get("speakerId"))
            .toList());
  }

  public Map<String, Object> detail(Principal p, String audience, UUID eid) {
    return tx.read(
        () -> {
          var e = event(p, audience, eid);
          boolean owner = audience.equals("owner");
          if (audience.equals("summary")) return summary(e);
          var sessions = sessionRows(eid, owner);
          Map<String, Object> dto = new LinkedHashMap<>();
          dto.put("event", e);
          dto.put("sessions", sessions);
          dto.put(
              "rooms",
              sql.rows(
                  owner
                      ? "select * from rooms order by name,id"
                      : "select distinct r.* from rooms r join sessions s on s.room_id=r.id where"
                          + " s.event_id=? and s.status='SCHEDULED' order by r.name,r.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          dto.put(
              "venues",
              sql.rows(
                  owner
                      ? "select * from venues order by name,id"
                      : "select distinct v.* from venues v join rooms r on r.venue_id=v.id join"
                          + " sessions s on s.room_id=r.id where s.event_id=? and"
                          + " s.status='SCHEDULED' order by v.name,v.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          dto.put(
              "speakers",
              sql.rows(
                  owner
                      ? "select * from speakers order by name,id"
                      : "select distinct p.id,p.name,p.bio,p.active from speakers p join"
                          + " session_speakers x on x.speaker_id=p.id join sessions s on"
                          + " s.id=x.session_id where s.event_id=? and s.status='SCHEDULED' order"
                          + " by p.name,p.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          Map<String, Object> counts = new LinkedHashMap<>();
          for (var s : sessions)
            counts.put(
                s.get("id").toString(),
                s.get("mode").equals("OPEN")
                    ? 0
                    : sql.jdbc()
                        .queryForObject(
                            "select count(*) from session_reservations where session_id=? and"
                                + " status='CONFIRMED'",
                            Integer.class,
                            s.get("id")));
          dto.put("counts", counts);
          if (owner) {
            dto.put("confirmed", confirmed(eid));
            dto.put(
                "staff",
                sql.rows(
                    "select u.id,u.email,u.display_name,u.role_code as role,u.active from users u"
                        + " join event_staff_assignments a on a.user_id=u.id where a.event_id=?"
                        + " order by u.display_name,u.id",
                    eid));
            dto.put(
                "eligibleStaff",
                sql.rows(
                    "select id,email,display_name,role_code as role,active from users where active"
                        + " and role_code='STAFF' order by display_name,id"));
            var availability = availability(e);
            var now = clock.instant();
            dto.put(
                "allowedActions",
                List.of(
                    action("editEvent", availability.editable(now)),
                    action("createSession", availability.editable(now)),
                    action("replaceStaff", !availability.terminal()),
                    action(
                        "publishEvent",
                        availability.publishable(now)
                            && !sessions.isEmpty()
                            && sessions.stream().anyMatch(s -> s.get("status").equals("SCHEDULED"))
                            && sessions.stream().noneMatch(s -> s.get("status").equals("DRAFT"))),
                    action("startEvent", availability.startable(now)),
                    action("completeEvent", availability.completable(now)),
                    action(
                        "cancelEvent",
                        availability.cancellable(now) || e.get("status").equals("CANCELLED"))));
            dto.put(
                "editableFields",
                availability.editable(now)
                    ? List.of(
                        "title",
                        "description",
                        "type",
                        "capacity",
                        "registrationOpensAt",
                        "registrationClosesAt",
                        "cancellationDeadline")
                    : List.of());
            if (availability.editable(now) && e.get("publishedAt") == null) {
              var fields = new ArrayList<>((List<String>) dto.get("editableFields"));
              fields.addAll(List.of("startsAt", "endsAt", "timezone"));
              dto.put("editableFields", fields);
            }
          }
          return dto;
        });
  }

  public Page<Map<String, Object>> catalogue(Principal p, String kind, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ORGANIZER"),
        () -> {
          requireKind(kind);
          return sql.page(
              "select * from " + kind,
              List.of(),
              o,
              Map.of("name", "name", "-name", "name desc"),
              kind.equals("rooms")
                  ? Map.of("active", "active", "venueId", "venue_id")
                  : Map.of("active", "active"),
              List.of("name"));
        });
  }

  public Map<String, Object> catalogueItem(Principal p, String kind, UUID id) {
    return sql.scoped(
        p,
        Set.of("ORGANIZER"),
        () -> {
          requireKind(kind);
          return sql.one("select * from " + kind + " where id=?", id);
        });
  }

  private void requireKind(String kind) {
    if (!Set.of("venues", "rooms", "speakers").contains(kind)) throw BusinessFailure.missing();
  }

  public Page<Map<String, Object>> sessions(Principal p, UUID eid, ReadOptions o) {
    return tx.read(
        () -> {
          var e = event(p, "owner", eid);
          var page =
              sql.page(
                  "select *,admission_mode as mode from sessions where event_id=?",
                  List.of(eid),
                  o,
                  Map.of("startsAt", "starts_at", "title", "title"),
                  Map.of("status", "status", "mode", "mode"),
                  List.of());
          page.items().forEach(this::decorateSession);
          page.items().forEach(s -> ownerHints(s, e));
          return page;
        });
  }

  private void ownerHints(Map<String, Object> s, Map<String, Object> e) {
    s.put(
        "confirmed",
        sql.jdbc()
            .queryForObject(
                "select count(*) from session_reservations where session_id=? and"
                    + " status='CONFIRMED'",
                Integer.class,
                s.get("id")));
    var now = clock.instant();
    boolean editable =
        availability(e).editable(now)
            && !s.get("status").equals("CANCELLED")
            && (s.get("startsAt") == null || now.isBefore((Instant) s.get("startsAt")));
    s.put(
        "allowedActions",
        List.of(
            action("editSession", editable),
            action("scheduleSession", editable),
            action("replaceSpeakers", editable),
            action("cancelSession", editable || s.get("status").equals("CANCELLED"))));
    var fields = new ArrayList<String>();
    if (editable) {
      fields.addAll(List.of("title", "description", "capacity", "roomId", "speakerIds"));
      if (s.get("publicAt") == null) fields.add("mode");
      if (((Number) s.get("confirmed")).intValue() == 0)
        fields.addAll(List.of("startsAt", "endsAt"));
      boolean history =
          sql.jdbc()
              .queryForObject(
                  "select exists(select 1 from session_reservations where session_id=?)",
                  Boolean.class,
                  s.get("id"));
      if (!history && s.get("mode").equals("RESERVATION_REQUIRED"))
        fields.addAll(List.of("reservationOpensAt", "reservationClosesAt"));
    }
    s.put("editableFields", fields);
  }

  public Map<String, Object> session(Principal p, UUID eid, UUID sid) {
    return tx.read(
        () -> {
          var e = event(p, "owner", eid);
          var s =
              sql.one(
                  "select *,admission_mode as mode from sessions where event_id=? and id=?",
                  eid,
                  sid);
          decorateSession(s);
          ownerHints(s, e);
          return s;
        });
  }

  private EventAvailability availability(Map<String, Object> e) {
    return new EventAvailability(
        (String) e.get("status"), (Instant) e.get("startsAt"), (Instant) e.get("endsAt"));
  }

  private Map<String, Object> action(String name, boolean enabled) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("action", name);
    result.put("enabled", enabled);
    result.put("reasonCode", enabled ? null : "INVALID_STATE");
    return result;
  }

  public Page<Map<String, Object>> staff(Principal p, UUID eid, boolean eligible, ReadOptions o) {
    return tx.read(
        () -> {
          event(p, "owner", eid);
          return sql.page(
              "select id,email,display_name,role_code as role,active from users u where "
                  + (eligible
                      ? "active and role_code='STAFF'"
                      : "exists(select 1 from event_staff_assignments a where a.event_id=? and"
                          + " a.user_id=u.id)"),
              eligible ? List.of() : List.of(eid),
              o,
              Map.of("displayName", "display_name"),
              Map.of(),
              List.of("display_name", "email"));
        });
  }
}
