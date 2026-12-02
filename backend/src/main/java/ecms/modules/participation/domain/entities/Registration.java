package ecms.modules.participation.domain.entities;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.participation.domain.policies.CancellationEligibility;
import ecms.shared.EventStatus;
import ecms.shared.ParticipationStatus;
import java.time.Instant;
import java.util.UUID;

public record Registration(
    UUID id,
    UUID eventId,
    UUID attendeeId,
    String code,
    ParticipationStatus status,
    Instant registeredAt,
    Instant cancelledAt) {
  public Registration(
      UUID id,
      UUID eventId,
      UUID attendeeId,
      String code,
      String status,
      Instant registeredAt,
      Instant cancelledAt) {
    this(
        id,
        eventId,
        attendeeId,
        code,
        ParticipationStatus.parse(status),
        registeredAt,
        cancelledAt);
  }

  public Registration {
    require(
        id != null
            && eventId != null
            && attendeeId != null
            && code != null
            && !code.isBlank()
            && registeredAt != null,
        "INVALID_INPUT",
        "Incomplete registration state.");
    require(
        status == ParticipationStatus.CONFIRMED && cancelledAt == null
            || status == ParticipationStatus.CANCELLED
                && cancelledAt != null
                && !cancelledAt.isBefore(registeredAt),
        "INVALID_INPUT",
        "Invalid registration history.");
  }

  public static Registration confirm(UUID eid, UUID user, String code, Instant now) {
    return new Registration(UUID.randomUUID(), eid, user, code, "CONFIRMED", now, null);
  }

  public boolean confirmed() {
    return status == ParticipationStatus.CONFIRMED;
  }

  public Registration cancel(
      Instant deadline, EventStatus eventStatus, boolean attended, Instant now) {
    if (!confirmed()) return this;
    require(
        CancellationEligibility.registration(eventStatus, deadline, attended, now),
        "CANCELLATION_CLOSED",
        "Cancellation is closed or event attendance already exists.");
    return new Registration(id, eventId, attendeeId, code, "CANCELLED", registeredAt, now);
  }
}
