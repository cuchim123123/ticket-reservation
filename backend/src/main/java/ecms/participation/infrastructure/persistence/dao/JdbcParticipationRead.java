package ecms.participation.infrastructure.persistence.dao;

import static ecms.shared.BusinessFailure.*;

import ecms.infrastructure.ProjectionMapper;
import ecms.infrastructure.ProjectionSql;
import ecms.participation.application.ports.dao.OperationsDao;
import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.AgendaEntryView;
import ecms.participation.application.readmodel.MyDataView;
import ecms.participation.application.readmodel.NoticeView;
import ecms.participation.application.readmodel.OperatorRegistrationView;
import ecms.participation.application.readmodel.ParticipantsView;
import ecms.participation.application.readmodel.RegistrationDetailView;
import ecms.participation.application.readmodel.ReportView;
import ecms.participation.application.readmodel.ReservationDetailView;
import ecms.participation.domain.policies.CancellationEligibility;
import ecms.shared.EventStatus;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public final class JdbcParticipationRead implements OperationsDao, PersonalDao {
  private final ProjectionMapper projections;
  private final ProjectionSql sql;
  private final TransactionRunner tx;
  private final Clock clock;
  private final ecms.participation.application.ports.dao.WaitlistDao waitlists;

  public JdbcParticipationRead(
      ProjectionMapper projections,
      ProjectionSql s,
      TransactionRunner t,
      Clock clock,
      ecms.participation.application.ports.dao.WaitlistDao waitlists) {
    this.projections = projections;
    sql = s;
    tx = t;
    this.clock = clock;
    this.waitlists = waitlists;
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
select r.id,r.event_id,r.attendee_id,r.status,r.registered_at,r.cancelled_at,r.code,e.id as parent_id,e.organizer_id as parent_organizer_id,e.title as parent_title,e.description as parent_description,e.type as parent_type,e.timezone as parent_timezone,e.starts_at as parent_starts_at,e.ends_at as parent_ends_at,e.capacity as parent_capacity,e.registration_opens_at as parent_registration_opens_at,e.registration_closes_at as parent_registration_closes_at,e.cancellation_deadline as parent_cancellation_deadline,e.status as parent_status,e.published_at as parent_published_at,(select revision from event_covers where event_id=e.id) as parent_cover_key,u.display_name,u.email,a.checked_in_at,a.staff_id,(a.registration_id is not null) as attended
from event_registrations r join events e on e.id=r.event_id join users u on u.id=r.attendee_id left join event_attendance a on a.registration_id=r.id where
"""
        + predicate;
  }

  private String reservationSql(String predicate) {
    return """
select r.id,r.event_id,r.session_id,r.registration_id,r.reserved_at,r.cancelled_at,r.status,s.title as session_title,s.starts_at as session_starts_at,p.attendee_id,p.code as parent_code,a.checked_in_at,a.staff_id,(a.reservation_id is not null) as attended,u.display_name,u.email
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
    var event = new LinkedHashMap<String, Object>();
    for (String key :
        List.of(
            "id",
            "organizerId",
            "title",
            "description",
            "type",
            "timezone",
            "startsAt",
            "endsAt",
            "capacity",
            "registrationOpensAt",
            "registrationClosesAt",
            "cancellationDeadline",
            "status",
            "publishedAt",
            "coverKey"))
      event.put(key, r.remove("parent" + Character.toUpperCase(key.charAt(0)) + key.substring(1)));
    if (detail) {
      r.put("event", event);
      boolean canCancel =
          r.get("status").equals("CANCELLED")
              || CancellationEligibility.registration(
                  EventStatus.parse((String) event.get("status")),
                  (Instant) event.get("cancellationDeadline"),
                  r.get("attendance") != null,
                  clock.instant());
      r.put("allowedActions", List.of(cancelAction("cancelRegistration", canCancel)));
    }
  }

  private void reservationRow(Map<String, Object> r, boolean detail, UUID viewer) {
    attendance(r);
    r.remove("parentCode");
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
select s.id,s.event_id,s.title,s.description,s.capacity,s.status,s.public_at,s.room_id,s.starts_at,s.ends_at,s.reservation_opens_at,s.reservation_closes_at,s.admission_mode as mode,array(select speaker_id from session_speakers where session_id=s.id order by speaker_id) as speaker_ids from sessions s where s.public_at is not null and exists
(select 1 from event_registrations r where r.event_id=s.event_id and r.attendee_id=?) order by s.starts_at,s.room_id,s.id
""",
            user);
    return rows;
  }

  private Map<String, Object> loadPersonal(Principal p) {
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
                  "select"
                      + " e.id,e.organizer_id,e.title,e.description,e.type,e.timezone,e.starts_at,e.ends_at,e.capacity,e.registration_opens_at,e.registration_closes_at,e.cancellation_deadline,e.status,e.published_at,(select"
                      + " revision from event_covers where event_id=e.id) as cover_key from events"
                      + " e where exists(select 1 from event_registrations r where r.event_id=e.id"
                      + " and r.attendee_id=?)",
                  p.id()),
              "sessions",
              publicHistorySessions(p.id()),
              "rooms",
              sql.rows(
                  """
select r.id,r.venue_id,r.name,r.capacity,r.active from rooms r where exists(select 1 from sessions s join event_registrations x on x.event_id=s.event_id where s.room_id=r.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()),
              "venues",
              sql.rows(
                  """
select v.id,v.name,v.address,v.active from venues v where exists(select 1 from rooms r join sessions s on s.room_id=r.id join event_registrations x on x.event_id=s.event_id where r.venue_id=v.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()),
              "waitlist",
              waitlists.personalEntries(p.id(), clock.instant()),
              "speakers",
              sql.rows(
                  """
select q.id,q.name,q.bio,q.active from speakers q where exists(select 1 from session_speakers z join sessions s on s.id=z.session_id join event_registrations x on x.event_id=s.event_id where z.speaker_id=q.id and s.public_at is not null and x.attendee_id=?)
""",
                  p.id()));
        });
  }

  private Page<Map<String, Object>> loadRegistrations(Principal p, ReadOptions o) {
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

  private Map<String, Object> loadRegistration(Principal p, UUID rid) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var r = sql.one(registrationSql("r.id=? and r.attendee_id=?"), rid, p.id());
          registrationRow(r, false, true, true);
          return r;
        });
  }

  private Page<Map<String, Object>> loadReservations(Principal p, ReadOptions o) {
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
            "select"
                + " s.id,s.event_id,s.title,s.description,s.capacity,s.status,s.public_at,s.room_id,s.starts_at,s.ends_at,s.reservation_opens_at,s.reservation_closes_at,s.admission_mode"
                + " as mode,array(select speaker_id from session_speakers where session_id=s.id"
                + " order by speaker_id) as speaker_ids from sessions s where event_id=? and"
                + " status<>'DRAFT' order by starts_at,id",
            eid);
    return rows;
  }

  private Map<String, Object> loadParticipants(Principal p, UUID eid) {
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

  private Page<Map<String, Object>> loadParticipantRegistrations(
      Principal p, UUID eid, ReadOptions o) {
    return tx.read(
        () -> {
          var role = operator(p, eid, false);
          var filters = new HashMap<>(o.filters());
          var ids = filters.remove("registrationIds");
          var predicate = "r.event_id=?";
          var parameters = new ArrayList<Object>();
          parameters.add(eid);
          if (ids != null) {
            var selected = Arrays.stream(ids.split(",")).map(UUID::fromString).toList();
            predicate += " and r.id in (" + ecms.infrastructure.Sql.marks(selected.size()) + ")";
            parameters.addAll(selected);
          }
          var options = new ReadOptions(o.page(), o.pageSize(), o.sort(), filters);
          var page =
              sql.page(
                  registrationSql(predicate),
                  parameters,
                  options,
                  Map.of("-registeredAt", "registered_at desc", "displayName", "display_name"),
                  Map.of("status", "status", "attended", "attended"),
                  role.equals("STAFF")
                      ? List.of("display_name", "email", "code")
                      : List.of("display_name", "email"));
          page.items().forEach(r -> registrationRow(r, true, role.equals("STAFF"), false));
          return page;
        });
  }

  private Page<Map<String, Object>> loadParticipantReservations(
      Principal p, UUID eid, UUID sid, ReadOptions o) {
    return tx.read(
        () -> {
          var role = operator(p, eid, false);
          sql.one("select id from sessions where id=? and event_id=?", sid, eid);
          var page =
              sql.page(
                  reservationSql("r.event_id=? and r.session_id=?"),
                  List.of(eid, sid),
                  o,
                  Map.of("-reservedAt", "reserved_at desc"),
                  Map.of("status", "status", "attended", "attended"),
                  role.equals("STAFF")
                      ? List.of("display_name", "email", "parent_code")
                      : List.of("display_name", "email"));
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

  private Map<String, Object> loadReport(Principal p, UUID eid) {
    return tx.read(
        () -> {
          operator(p, eid, true);
          var result =
              counts("event_registrations", "event_attendance", "registration_id", "event_id", eid);
          result.put("eventId", eid);
          var summaries = new HashMap<Object, Map<String, Object>>();
          for (var row :
              sql.rows(
                  "select s.id,count(r.id) filter(where r.status='CONFIRMED') as"
                      + " confirmed,count(r.id) filter(where r.status='CANCELLED') as"
                      + " cancelled,count(a.reservation_id) as checked_in from sessions s left join"
                      + " session_reservations r on r.session_id=s.id left join session_attendance"
                      + " a on a.reservation_id=r.id where s.event_id=? group by s.id",
                  eid)) {
            long confirmed = ((Number) row.get("confirmed")).longValue();
            row.put(
                "rate",
                confirmed == 0 ? null : ((Number) row.get("checkedIn")).doubleValue() / confirmed);
            summaries.put(row.remove("id"), row);
          }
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
                            s.get("mode").equals("OPEN") ? null : summaries.get(s.get("id")));
                        return r;
                      })
                  .toList());
          return result;
        });
  }

  private Page<Map<String, Object>> loadNotices(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ATTENDEE"),
        () -> {
          var page =
              sql.page(
                  "select"
                      + " id,user_id,event_id,session_id,type,title,message,created_at,read_at,read_at"
                      + " is null as unread from notifications where user_id=?",
                  List.of(p.id()),
                  o,
                  Map.of("-createdAt", "created_at desc"),
                  Map.of("unread", "unread"),
                  List.of());
          page.items().forEach(n -> n.remove("unread"));
          return page;
        });
  }

  private Page<Map<String, Object>> loadAgenda(Principal p, ReadOptions o) {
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

  public ParticipantsView eventParticipants(Principal actor, UUID eid) {
    return projections.one(loadParticipants(actor, eid), ParticipantsView.class);
  }

  public Page<OperatorRegistrationView> participantRegistrations(
      Principal actor, UUID eid, ReadOptions options) {
    return projections.page(
        loadParticipantRegistrations(actor, eid, options), OperatorRegistrationView.class);
  }

  public Page<ReservationDetailView> participantReservations(
      Principal actor, UUID eid, UUID sid, ReadOptions options) {
    return projections.page(
        loadParticipantReservations(actor, eid, sid, options), ReservationDetailView.class);
  }

  public ReportView eventReport(Principal actor, UUID eid) {
    return projections.one(loadReport(actor, eid), ReportView.class);
  }

  public MyDataView myParticipation(Principal actor) {
    return projections.one(loadPersonal(actor), MyDataView.class);
  }

  public Page<RegistrationDetailView> myRegistrations(Principal actor, ReadOptions options) {
    return projections.page(loadRegistrations(actor, options), RegistrationDetailView.class);
  }

  public RegistrationDetailView myRegistration(Principal actor, UUID rid) {
    return projections.one(loadRegistration(actor, rid), RegistrationDetailView.class);
  }

  public Page<ReservationDetailView> myReservations(Principal actor, ReadOptions options) {
    return projections.page(loadReservations(actor, options), ReservationDetailView.class);
  }

  public Page<AgendaEntryView> myAgenda(Principal actor, ReadOptions options) {
    return projections.page(loadAgenda(actor, options), AgendaEntryView.class);
  }

  public Page<NoticeView> myNotifications(Principal actor, ReadOptions options) {
    return projections.page(loadNotices(actor, options), NoticeView.class);
  }
}
