package ecms.modules.planning.domain.entities;


import static ecms.shared.BusinessFailure.*;

import ecms.modules.planning.domain.valueobjects.Allocation;
import ecms.modules.planning.domain.valueobjects.SessionDetails;
import ecms.shared.AdmissionMode;
import ecms.shared.SessionStatus;
import ecms.shared.TimeRange;
import ecms.shared.Values;
import java.time.Instant;
import java.util.*;

public final class Session {
  private final UUID id, eventId;
  private SessionDetails details;
  private SessionStatus status;
  private Instant publicAt;
  private Allocation allocation;
  private List<UUID> speakers;

  private Session(
      UUID id,
      UUID eventId,
      SessionDetails d,
      String status,
      Instant publicAt,
      Allocation a,
      List<UUID> speakers) {
    require(
        id != null
            && eventId != null
            && d != null
            && status != null
            && Set.of("DRAFT", "SCHEDULED", "CANCELLED").contains(status),
        "INVALID_INPUT",
        "Invalid session state.");
    require(
        !status.equals("DRAFT") || a == null && publicAt == null,
        "INVALID_INPUT",
        "Draft sessions must be unallocated and private.");
    require(
        !status.equals("SCHEDULED") || a != null,
        "INVALID_INPUT",
        "Scheduled sessions require an allocation.");
    require(
        publicAt == null || a != null, "INVALID_INPUT", "Public sessions require an allocation.");
    if (a != null) a.validate(d.mode());
    this.id = id;
    this.eventId = eventId;
    details = d;
    this.status = SessionStatus.parse(status);
    this.publicAt = publicAt;
    allocation = a;
    this.speakers = List.copyOf(speakers);
  }

  public static Session draft(UUID eid, SessionDetails d) {
    return new Session(UUID.randomUUID(), eid, d, "DRAFT", null, null, List.of());
  }

  public static Session restore(
      UUID id,
      UUID eid,
      SessionDetails d,
      String status,
      Instant pub,
      Allocation a,
      List<UUID> ids) {
    return new Session(id, eid, d, status, pub, a, ids);
  }

  public void future(Instant now) {
    require(
        status != SessionStatus.CANCELLED
            && (allocation == null || now.isBefore(allocation.startsAt())),
        "INVALID_STATE",
        "Only draft or future sessions may change.");
  }

  public void revise(SessionDetails d, Event event, int confirmed, int roomCapacity, Instant now) {
    event.requireEditable(now);
    future(now);
    require(
        publicAt == null || details.mode().equals(d.mode()),
        "INVALID_STATE",
        "Public admission mode is frozen.");
    require(
        d.capacity() >= confirmed && (allocation == null || d.capacity() <= roomCapacity),
        "INVALID_INPUT",
        "Capacity conflicts with bookings or room.");
    if (allocation != null && !d.mode().equals(details.mode())) {
      allocation =
          new Allocation(
              allocation.roomId(),
              allocation.startsAt(),
              allocation.endsAt(),
              d.mode() == AdmissionMode.OPEN ? null : event.details().registrationOpensAt(),
              d.mode() == AdmissionMode.OPEN ? null : allocation.startsAt());
      allocation.validate(d.mode());
    }
    details = d;
  }

  public boolean schedule(Allocation a, Event event, int booked, boolean history, Instant now) {
    event.requireEditable(now);
    future(now);
    a.validate(details.mode());
    require(
        event.details().range().contains(a.range()),
        "INVALID_INPUT",
        "Session must fit inside its event.");
    require(
        event.publishedAt() == null || now.isBefore(a.startsAt()),
        "INVALID_STATE",
        "Public sessions must be scheduled in the future.");
    require(
        booked == 0
            || allocation != null
                && allocation.startsAt().equals(a.startsAt())
                && allocation.endsAt().equals(a.endsAt()),
        "INVALID_STATE",
        "Cancel and replace a booked session to change its time.");
    require(
        !history
            || Objects.equals(allocation.reservationOpensAt(), a.reservationOpensAt())
                && Objects.equals(allocation.reservationClosesAt(), a.reservationClosesAt()),
        "INVALID_STATE",
        "Reservation windows are frozen after booking history.");
    boolean changed = !Objects.equals(allocation, a);
    allocation = a;
    status = SessionStatus.SCHEDULED;
    if (event.publishedAt() != null && publicAt == null) publicAt = now;
    return changed;
  }

  public boolean replaceSpeakers(List<UUID> ids, Event event, Instant now) {
    event.requireEditable(now);
    future(now);
    ids = Values.unique(ids);
    boolean changed = !new HashSet<>(speakers).equals(new HashSet<>(ids));
    speakers = ids;
    return changed;
  }

  public void markPublic(Instant now) {
    if (status == SessionStatus.SCHEDULED && publicAt == null) publicAt = now;
  }

  public boolean cancel(Event event, Instant now) {
    if (status == SessionStatus.CANCELLED) return false;
    event.requireEditable(now);
    future(now);
    status = SessionStatus.CANCELLED;
    return true;
  }

  public void cancelByEvent() {
    status = SessionStatus.CANCELLED;
  }

  public UUID id() {
    return id;
  }

  public UUID eventId() {
    return eventId;
  }

  public SessionDetails details() {
    return details;
  }

  public SessionStatus status() {
    return status;
  }

  public Instant publicAt() {
    return publicAt;
  }

  public Allocation allocation() {
    return allocation;
  }

  public List<UUID> speakers() {
    return speakers;
  }

  public TimeRange range() {
    return allocation.range();
  }
}
