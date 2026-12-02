package ecms.modules.planning.infrastructure.persistence.dao;

import ecms.infrastructure.ProjectionMapper;
import ecms.infrastructure.ProjectionSql;
import ecms.modules.planning.application.ports.dao.CatalogueDao;
import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.EventDataView;
import ecms.modules.planning.application.readmodel.OwnerSessionView;
import ecms.modules.planning.application.readmodel.RoomView;
import ecms.modules.planning.application.readmodel.SpeakerView;
import ecms.modules.planning.application.readmodel.UserView;
import ecms.modules.planning.application.readmodel.VenueView;
import ecms.modules.planning.application.readmodel.WorkspaceView;
import ecms.modules.planning.domain.policies.EventAvailability;
import ecms.shared.BusinessFailure;
import ecms.shared.EventStatus;
import ecms.shared.EventSummaryView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public final class JdbcPlanningRead implements CatalogueDao, ProgrammeDao {
  private final ProjectionMapper projections;
  private final ProjectionSql sql;
  private final TransactionRunner tx;
  private final Clock clock;

  public JdbcPlanningRead(
      ProjectionMapper projections, ProjectionSql s, TransactionRunner t, Clock clock) {
    this.projections = projections;
    sql = s;
    tx = t;
    this.clock = clock;
  }

  private static final String FOLLOWING =
      "exists (select 1 from event_subscriptions f where f.event_id=e.id and f.user_id=?)";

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
      case "subscribed" -> {
        sql.role(p, Set.of("ATTENDEE"));
        yield new Scope("e.published_at is not null and " + FOLLOWING, List.of(p.id()));
      }
      case "public-detail", "summary" ->
          p == null
              ? new Scope("e.status in ('PUBLISHED','ONGOING','COMPLETED')", List.of())
              : new Scope(
                  "(e.status in ('PUBLISHED','ONGOING','COMPLETED') or (e.status='CANCELLED' and"
                      + " e.published_at is not null and ("
                      + FOLLOWING
                      + " or exists (select 1 from notifications n where n.event_id=e.id and"
                      + " n.user_id=? and n.type='EVENT_CANCELLED') or exists (select 1 from"
                      + " event_registrations r where r.event_id=e.id and r.attendee_id=?))))",
                  List.of(p.id(), p.id(), p.id()));
      default -> new Scope("e.status in ('PUBLISHED','ONGOING','COMPLETED')", List.of());
    };
  }

  private Map<String, Object> event(Principal p, String audience, UUID eid) {
    var scope = scope(p, audience);
    var arguments = new ArrayList<Object>();
    arguments.add(p == null ? null : p.id());
    arguments.add(eid);
    arguments.addAll(scope.arguments());
    return sql.one(
        "select "
            + FOLLOWING
            + " as subscribed,"
            + " e.id,e.organizer_id,e.title,e.description,e.type,e.timezone,e.starts_at,e.ends_at,e.capacity,e.registration_opens_at,e.registration_closes_at,e.cancellation_deadline,e.status,e.published_at,(select"
            + " revision from event_covers where event_id=e.id) as cover_key,(select count(*) from"
            + " event_registrations r where r.event_id=e.id and r.status='CONFIRMED') as"
            + " confirmed_count,array(select distinct v.name from sessions ps join rooms r on"
            + " r.id=ps.room_id join venues v on v.id=r.venue_id where ps.event_id=e.id and"
            + " ps.status='SCHEDULED' order by v.name) as venue_names from events e where e.id=?"
            + " and "
            + scope.predicate(),
        arguments.toArray());
  }

  private Page<Map<String, Object>> loadEvents(Principal p, String audience, ReadOptions o) {
    return tx.read(
        () -> {
          var scope = scope(p, audience);
          var criteria =
              EventDiscoveryFilters.apply(scope.predicate(), scope.arguments(), o, clock.instant());
          var filters = new HashMap<>(criteria.page().filters());
          var space = filters.remove("space");
          BusinessFailure.require(
              space == null || Set.of("available", "full").contains(space),
              "INVALID_REQUEST",
              "Choose a valid capacity filter.");
          var capacity =
              space == null
                  ? ""
                  : (space.equals("full")
                      ? " where confirmed_count>=capacity"
                      : " where confirmed_count<capacity");
          var arguments = new ArrayList<Object>();
          arguments.add(p == null ? null : p.id());
          arguments.addAll(criteria.arguments());
          var page =
              sql.page(
                  "select * from (select "
                      + FOLLOWING
                      + " as subscribed,"
                      + " e.id,e.organizer_id,e.title,e.description,e.type,e.timezone,e.starts_at,e.ends_at,e.capacity,e.registration_opens_at,e.registration_closes_at,e.cancellation_deadline,e.status,e.published_at,(select"
                      + " revision from event_covers where event_id=e.id) as cover_key,(select"
                      + " count(*) from event_registrations r where r.event_id=e.id and"
                      + " r.status='CONFIRMED') as confirmed_count,array(select distinct v.name"
                      + " from sessions ps join rooms r on r.id=ps.room_id join venues v on"
                      + " v.id=r.venue_id where ps.event_id=e.id and ps.status='SCHEDULED' order by"
                      + " v.name) as venue_names from events e where "
                      + criteria.predicate()
                      + ") events_with_capacity"
                      + capacity,
                  arguments,
                  new ReadOptions(o.page(), o.pageSize(), o.sort(), filters),
                  Map.of(
                      "startsAt",
                      "starts_at",
                      "-startsAt",
                      "starts_at desc",
                      "title",
                      "lower(title)",
                      "-publishedAt",
                      "published_at desc",
                      "-seatsLeft",
                      "(capacity-confirmed_count) desc"),
                  Map.of("status", "status", "type", "type"),
                  List.of("title", "description"));
          return new Page<>(
              page.items().stream().map(e -> summary(e)).toList(),
              page.page(),
              page.pageSize(),
              page.total());
        });
  }

  public Map<String, Object> summary(Map<String, Object> event) {
    return Map.of(
        "confirmed",
        event.remove("confirmedCount"),
        "venues",
        event.remove("venueNames"),
        "event",
        event);
  }

  public List<Map<String, Object>> sessionRows(UUID eid, boolean privateView) {
    var rows =
        sql.rows(
            "select"
                + " s.id,s.event_id,s.title,s.description,s.capacity,s.status,s.public_at,s.room_id,s.starts_at,s.ends_at,s.reservation_opens_at,s.reservation_closes_at,s.admission_mode"
                + " as mode,array(select speaker_id from session_speakers where session_id=s.id"
                + " order by speaker_id) as speaker_ids,(select count(*) from session_reservations"
                + " r where r.session_id=s.id and r.status='CONFIRMED') as confirmed from sessions"
                + " s where event_id=?"
                + (privateView ? "" : " and status='SCHEDULED'")
                + " order by starts_at nulls last,room_id,id",
            eid);
    return rows;
  }

  private Map<String, Object> loadDetail(Principal p, String audience, UUID eid) {
    return tx.read(
        () -> {
          var e = event(p, audience, eid);
          boolean owner = audience.equals("owner");
          if (audience.equals("summary")) return summary(e);
          var count = e.remove("confirmedCount");
          e.remove("venueNames");
          var sessions = sessionRows(eid, owner);
          Map<String, Object> dto = new LinkedHashMap<>();
          dto.put("event", e);
          dto.put("sessions", sessions);
          dto.put(
              "rooms",
              sql.rows(
                  owner
                      ? "select id,venue_id,name,capacity,active from rooms order by name,id"
                      : "select distinct r.id,r.venue_id,r.name,r.capacity,r.active from rooms r"
                          + " join sessions s on s.room_id=r.id where s.event_id=? and"
                          + " s.status='SCHEDULED' order by r.name,r.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          dto.put(
              "venues",
              sql.rows(
                  owner
                      ? "select id,name,address,active from venues order by name,id"
                      : "select distinct v.id,v.name,v.address,v.active from venues v join rooms r"
                          + " on r.venue_id=v.id join sessions s on s.room_id=r.id where"
                          + " s.event_id=? and s.status='SCHEDULED' order by v.name,v.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          dto.put(
              "speakers",
              sql.rows(
                  owner
                      ? "select id,name,bio,active,contact_email from speakers order by name,id"
                      : "select distinct p.id,p.name,p.bio,p.active from speakers p join"
                          + " session_speakers x on x.speaker_id=p.id join sessions s on"
                          + " s.id=x.session_id where s.event_id=? and s.status='SCHEDULED' order"
                          + " by p.name,p.id",
                  owner ? new Object[] {} : new Object[] {eid}));
          Map<String, Object> counts = new LinkedHashMap<>();
          for (var s : sessions) counts.put(s.get("id").toString(), s.remove("confirmed"));
          dto.put("counts", counts);
          dto.put("confirmed", count);
          if (owner) {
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

  private Page<Map<String, Object>> loadCatalogue(Principal p, String kind, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ORGANIZER"),
        () -> {
          requireKind(kind);
          return sql.page(
              "select " + catalogueColumns(kind) + " from " + kind,
              List.of(),
              o,
              Map.of("name", "name", "-name", "name desc"),
              kind.equals("rooms")
                  ? Map.of("active", "active", "venueId", "venue_id")
                  : Map.of("active", "active"),
              List.of("name"));
        });
  }

  private Map<String, Object> loadCatalogueItem(Principal p, String kind, UUID id) {
    return sql.scoped(
        p,
        Set.of("ORGANIZER"),
        () -> {
          requireKind(kind);
          return sql.one("select " + catalogueColumns(kind) + " from " + kind + " where id=?", id);
        });
  }

  private String catalogueColumns(String kind) {
    return switch (kind) {
      case "rooms" -> "id,name,venue_id,capacity,active";
      case "venues" -> "id,name,address,active";
      case "speakers" -> "id,name,bio,active,contact_email";
      default -> throw BusinessFailure.missing();
    };
  }

  private void requireKind(String kind) {
    if (!Set.of("venues", "rooms", "speakers").contains(kind)) throw BusinessFailure.missing();
  }

  private Page<Map<String, Object>> loadSessions(Principal p, UUID eid, ReadOptions o) {
    return tx.read(
        () -> {
          var e = event(p, "owner", eid);
          var page =
              sql.page(
                  "select"
                      + " s.id,s.event_id,s.title,s.description,s.capacity,s.status,s.public_at,s.room_id,s.starts_at,s.ends_at,s.reservation_opens_at,s.reservation_closes_at,s.admission_mode"
                      + " as mode,array(select speaker_id from session_speakers where"
                      + " session_id=s.id order by speaker_id) as speaker_ids,(select count(*) from"
                      + " session_reservations r where r.session_id=s.id and r.status='CONFIRMED')"
                      + " as confirmed,exists(select 1 from session_reservations r where"
                      + " r.session_id=s.id) as history from sessions s where event_id=?",
                  List.of(eid),
                  o,
                  Map.of("startsAt", "starts_at", "title", "title"),
                  Map.of("status", "status", "mode", "mode"),
                  List.of());
          page.items().forEach(s -> ownerHints(s, e));
          return page;
        });
  }

  private void ownerHints(Map<String, Object> s, Map<String, Object> e) {
    boolean history = (Boolean) s.remove("history");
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

      if (!history && s.get("mode").equals("RESERVATION_REQUIRED"))
        fields.addAll(List.of("reservationOpensAt", "reservationClosesAt"));
    }
    s.put("editableFields", fields);
  }

  private Map<String, Object> loadSession(Principal p, UUID eid, UUID sid) {
    return tx.read(
        () -> {
          var e = event(p, "owner", eid);
          var s =
              sql.one(
                  "select"
                      + " s.id,s.event_id,s.title,s.description,s.capacity,s.status,s.public_at,s.room_id,s.starts_at,s.ends_at,s.reservation_opens_at,s.reservation_closes_at,s.admission_mode"
                      + " as mode,array(select speaker_id from session_speakers where"
                      + " session_id=s.id order by speaker_id) as speaker_ids,(select count(*) from"
                      + " session_reservations r where r.session_id=s.id and r.status='CONFIRMED')"
                      + " as confirmed,exists(select 1 from session_reservations r where"
                      + " r.session_id=s.id) as history from sessions s where event_id=? and id=?",
                  eid,
                  sid);
          ownerHints(s, e);
          return s;
        });
  }

  private EventAvailability availability(Map<String, Object> e) {
    return new EventAvailability(
        EventStatus.parse((String) e.get("status")),
        (Instant) e.get("startsAt"),
        (Instant) e.get("endsAt"));
  }

  private Map<String, Object> action(String name, boolean enabled) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("action", name);
    result.put("enabled", enabled);
    result.put("reasonCode", enabled ? null : "INVALID_STATE");
    return result;
  }

  private Page<Map<String, Object>> loadStaff(
      Principal p, UUID eid, boolean eligible, ReadOptions o) {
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

  public Page<VenueView> listVenues(Principal actor, ReadOptions options) {
    return projections.page(loadCatalogue(actor, "venues", options), VenueView.class);
  }

  public VenueView getVenue(Principal actor, UUID vid) {
    return projections.one(loadCatalogueItem(actor, "venues", vid), VenueView.class);
  }

  public Page<RoomView> listRooms(Principal actor, ReadOptions options) {
    return projections.page(loadCatalogue(actor, "rooms", options), RoomView.class);
  }

  public RoomView getRoom(Principal actor, UUID roomId) {
    return projections.one(loadCatalogueItem(actor, "rooms", roomId), RoomView.class);
  }

  public Page<SpeakerView> listSpeakers(Principal actor, ReadOptions options) {
    return projections.page(loadCatalogue(actor, "speakers", options), SpeakerView.class);
  }

  public SpeakerView getSpeaker(Principal actor, UUID speakerId) {
    return projections.one(loadCatalogueItem(actor, "speakers", speakerId), SpeakerView.class);
  }

  public Page<EventSummaryView> browseEvents(Principal viewer, ReadOptions options) {
    return projections.page(loadEvents(viewer, "public", options), EventSummaryView.class);
  }

  public Page<EventSummaryView> ownedEvents(Principal actor, ReadOptions options) {
    return projections.page(loadEvents(actor, "owner", options), EventSummaryView.class);
  }

  public Page<EventSummaryView> assignedEvents(Principal actor, ReadOptions options) {
    return projections.page(loadEvents(actor, "desk", options), EventSummaryView.class);
  }

  public Page<EventSummaryView> subscribedEvents(Principal actor, ReadOptions options) {
    return projections.page(loadEvents(actor, "subscribed", options), EventSummaryView.class);
  }

  public EventSummaryView publicEvent(Principal viewer, UUID eid) {
    return projections.one(loadDetail(viewer, "summary", eid), EventSummaryView.class);
  }

  public EventDataView publicAgenda(Principal viewer, UUID eid) {
    return projections.one(loadDetail(viewer, "public-detail", eid), EventDataView.class);
  }

  public WorkspaceView eventWorkspace(Principal actor, UUID eid) {
    return projections.one(loadDetail(actor, "owner", eid), WorkspaceView.class);
  }

  public Page<OwnerSessionView> ownedSessions(Principal actor, UUID eid, ReadOptions options) {
    return projections.page(loadSessions(actor, eid, options), OwnerSessionView.class);
  }

  public OwnerSessionView ownedSession(Principal actor, UUID eid, UUID sid) {
    return projections.one(loadSession(actor, eid, sid), OwnerSessionView.class);
  }

  public Page<UserView> assignedStaff(Principal actor, UUID eid, ReadOptions options) {
    return projections.page(loadStaff(actor, eid, false, options), UserView.class);
  }

  public Page<UserView> eligibleStaff(Principal actor, UUID eid, ReadOptions options) {
    return projections.page(loadStaff(actor, eid, true, options), UserView.class);
  }

  public EventDataView deskEvent(Principal actor, UUID eid) {
    return projections.one(loadDetail(actor, "desk", eid), EventDataView.class);
  }
}
