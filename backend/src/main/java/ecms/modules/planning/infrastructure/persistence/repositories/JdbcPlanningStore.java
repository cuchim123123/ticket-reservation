package ecms.modules.planning.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.*;

import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.domain.entities.Event;
import ecms.modules.planning.domain.entities.Session;
import ecms.modules.planning.domain.policies.SchedulingPolicy;
import ecms.modules.planning.domain.valueobjects.Allocation;
import ecms.modules.planning.domain.valueobjects.EventDetails;
import ecms.modules.planning.domain.valueobjects.SessionDetails;
import ecms.shared.BusinessFailure;
import java.util.*;
import org.springframework.jdbc.core.*;

public final class JdbcPlanningStore implements PlanningStore {
  private final JdbcTemplate jdbc;

  public JdbcPlanningStore(JdbcTemplate j) {
    jdbc = j;
  }

  private final RowMapper<Event> eventMapper =
      (r, n) ->
          Event.restore(
              uuid(r, "id"),
              uuid(r, "organizer_id"),
              new EventDetails(
                  r.getString("title"),
                  r.getString("description"),
                  r.getString("type"),
                  r.getString("timezone"),
                  instant(r, "starts_at"),
                  instant(r, "ends_at"),
                  r.getInt("capacity"),
                  instant(r, "registration_opens_at"),
                  instant(r, "registration_closes_at"),
                  instant(r, "cancellation_deadline")),
              r.getString("status"),
              instant(r, "published_at"));

  private Session mapSession(java.sql.ResultSet r, int n) throws java.sql.SQLException {
    UUID id = uuid(r, "id"), room = uuid(r, "room_id");
    var allocation =
        room == null
            ? null
            : new Allocation(
                room,
                instant(r, "starts_at"),
                instant(r, "ends_at"),
                instant(r, "reservation_opens_at"),
                instant(r, "reservation_closes_at"));
    var speakers = List.of((UUID[]) r.getArray("speaker_ids").getArray());
    return Session.restore(
        id,
        uuid(r, "event_id"),
        new SessionDetails(
            r.getString("title"),
            r.getString("description"),
            r.getString("admission_mode"),
            r.getInt("capacity")),
        r.getString("status"),
        instant(r, "public_at"),
        allocation,
        speakers);
  }

  public Event lockEvent(UUID id) {
    return jdbc.query("select * from events where id=? for no key update", eventMapper, id).stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Event event(UUID id) {
    return jdbc.query("select * from events where id=?", eventMapper, id).stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Session session(UUID e, UUID s) {
    return jdbc
        .query(
            "select s.*, array(select speaker_id from session_speakers where session_id=s.id order"
                + " by speaker_id) as speaker_ids from sessions s where id=? and event_id=?",
            this::mapSession,
            s,
            e)
        .stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public List<Session> programme(UUID e) {
    return jdbc.query(
        "select s.*, array(select speaker_id from session_speakers where session_id=s.id order by"
            + " speaker_id) as speaker_ids from sessions s where event_id=? order by id",
        this::mapSession,
        e);
  }

  public void save(Event e) {
    var d = e.details();
    jdbc.update(
        """
insert into events(id,organizer_id,title,description,type,timezone,starts_at,ends_at,capacity,registration_opens_at,registration_closes_at,cancellation_deadline,status,published_at)
values(?,?,?,?,?,?,?,?,?,?,?,?,?,?) on conflict(id) do update set title=excluded.title,description=excluded.description,type=excluded.type,
timezone=excluded.timezone,starts_at=excluded.starts_at,ends_at=excluded.ends_at,capacity=excluded.capacity,
registration_opens_at=excluded.registration_opens_at,registration_closes_at=excluded.registration_closes_at,
cancellation_deadline=excluded.cancellation_deadline,status=excluded.status,published_at=excluded.published_at
""",
        e.id(),
        e.organizerId(),
        d.title(),
        d.description(),
        d.type().name(),
        d.timezone(),
        time(d.startsAt()),
        time(d.endsAt()),
        d.capacity(),
        time(d.registrationOpensAt()),
        time(d.registrationClosesAt()),
        time(d.cancellationDeadline()),
        e.status().name(),
        time(e.publishedAt()));
  }

  public void save(Session s) {
    var d = s.details();
    var a = s.allocation();
    jdbc.update(
        """
insert into sessions(id,event_id,title,description,admission_mode,capacity,status,public_at,room_id,starts_at,ends_at,reservation_opens_at,reservation_closes_at)
values(?,?,?,?,?,?,?,?,?,?,?,?,?) on conflict(id) do update set title=excluded.title,description=excluded.description,
admission_mode=excluded.admission_mode,capacity=excluded.capacity,status=excluded.status,public_at=excluded.public_at,
room_id=excluded.room_id,starts_at=excluded.starts_at,ends_at=excluded.ends_at,
reservation_opens_at=excluded.reservation_opens_at,reservation_closes_at=excluded.reservation_closes_at
""",
        s.id(),
        s.eventId(),
        d.title(),
        d.description(),
        d.mode().name(),
        d.capacity(),
        s.status().name(),
        time(s.publicAt()),
        a == null ? null : a.roomId(),
        a == null ? null : time(a.startsAt()),
        a == null ? null : time(a.endsAt()),
        a == null ? null : time(a.reservationOpensAt()),
        a == null ? null : time(a.reservationClosesAt()));
  }

  public void updateSpeakers(UUID sessionId, List<UUID> previous, List<UUID> next) {
    for (var speaker : previous)
      if (!next.contains(speaker))
        jdbc.update(
            "delete from session_speakers where session_id=? and speaker_id=?", sessionId, speaker);
    for (var speaker : next)
      if (!previous.contains(speaker))
        jdbc.update(
            "insert into session_speakers(session_id,speaker_id) values(?,?)", sessionId, speaker);
  }

  public void lockAllocations(List<UUID> rooms, List<UUID> speakers) {
    var roomIds =
        rooms.stream()
            .filter(Objects::nonNull)
            .distinct()
            .sorted(Comparator.comparing(UUID::toString))
            .toList();
    var venueIds = new TreeSet<UUID>(Comparator.comparing(UUID::toString));
    for (UUID id : roomIds)
      venueIds.add(
          jdbc
              .query("select venue_id from rooms where id=?", (r, n) -> uuid(r, "venue_id"), id)
              .stream()
              .findFirst()
              .orElseThrow(BusinessFailure::missing));
    for (UUID id : venueIds)
      jdbc.queryForList("select id from venues where id=? for no key update", id);
    for (UUID id : roomIds)
      jdbc.queryForList("select id from rooms where id=? for no key update", id);
    for (UUID id :
        speakers.stream().distinct().sorted(Comparator.comparing(UUID::toString)).toList())
      if (jdbc.queryForList("select id from speakers where id=? for no key update", id).isEmpty())
        throw BusinessFailure.missing();
  }

  public SchedulingPolicy.Facts facts(Session s, Allocation a, List<UUID> speakers) {
    boolean active = true;
    int capacity = Integer.MAX_VALUE;
    boolean roomConflict = false, speakerConflict = false;
    if (a != null) {
      var room =
          jdbc.queryForMap(
              "select r.capacity,r.active and v.active as active from rooms r join venues v on"
                  + " v.id=r.venue_id where r.id=?",
              a.roomId());
      active = (boolean) room.get("active");
      capacity = (int) room.get("capacity");
      roomConflict =
          jdbc.queryForObject(
              """
select exists(select 1 from sessions s join events e on e.id=s.event_id where s.id<>? and s.status='SCHEDULED'
and e.status<>'CANCELLED' and s.room_id=? and s.starts_at<? and ?<s.ends_at)
""",
              Boolean.class,
              s.id(),
              a.roomId(),
              time(a.endsAt()),
              time(a.startsAt()));
    }
    boolean speakersActive = true;
    for (UUID id : speakers) {
      speakersActive &=
          Boolean.TRUE.equals(
              jdbc.queryForObject("select active from speakers where id=?", Boolean.class, id));
      if (a != null)
        speakerConflict |=
            jdbc.queryForObject(
                """
select exists(select 1 from session_speakers x join sessions s on s.id=x.session_id join events e on e.id=s.event_id
where x.speaker_id=? and s.id<>? and s.status='SCHEDULED' and e.status<>'CANCELLED' and s.starts_at<? and ?<s.ends_at)
""",
                Boolean.class,
                id,
                s.id(),
                time(a.endsAt()),
                time(a.startsAt()));
    }
    return new SchedulingPolicy.Facts(
        active, capacity, roomConflict, speakersActive, speakerConflict);
  }

  public int roomCapacity(UUID id) {
    return jdbc.queryForObject("select capacity from rooms where id=?", Integer.class, id);
  }

  public void replaceStaff(UUID e, List<UUID> users) {
    // The identity port already validated and locked every selected user.
    var current =
        jdbc.queryForList(
            "select user_id from event_staff_assignments where event_id=?", UUID.class, e);
    var desired = Set.copyOf(users);
    for (var id : current)
      if (!desired.contains(id))
        jdbc.update("delete from event_staff_assignments where event_id=? and user_id=?", e, id);
    for (var id : desired)
      if (!current.contains(id))
        jdbc.update("insert into event_staff_assignments(event_id,user_id) values(?,?)", e, id);
  }

  public boolean assigned(UUID e, UUID u) {
    return jdbc.queryForObject(
        "select exists(select 1 from event_staff_assignments where event_id=? and user_id=?)",
        Boolean.class,
        e,
        u);
  }

  public boolean activeReferences(UUID u) {
    return jdbc.queryForObject(
        """
select exists(select 1 from events where organizer_id=? and status in ('DRAFT','PUBLISHED','ONGOING'))
or exists(select 1 from event_staff_assignments a join events e on e.id=a.event_id where a.user_id=? and e.status in ('DRAFT','PUBLISHED','ONGOING'))
""",
        Boolean.class,
        u,
        u);
  }
}
