package ecms.participation.domain;

import static ecms.shared.BusinessFailure.require;

import java.time.Instant;
import java.util.UUID;

public record Registration(
    UUID id,
    UUID eventId,
    UUID attendeeId,
    String code,
    String status,
    Instant registeredAt,
    Instant cancelledAt) {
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
        "CONFIRMED".equals(status) && cancelledAt == null
            || "CANCELLED".equals(status)
                && cancelledAt != null
                && !cancelledAt.isBefore(registeredAt),
        "INVALID_INPUT",
        "Invalid registration history.");
  }

  public static Registration confirm(UUID eid, UUID user, String code, Instant now) {
    return new Registration(UUID.randomUUID(), eid, user, code, "CONFIRMED", now, null);
  }

  public boolean confirmed() {
    return status.equals("CONFIRMED");
  }

  public Registration cancel(Instant deadline, String eventStatus, boolean attended, Instant now) {
    if (!confirmed()) return this;
    require(
        CancellationEligibility.registration(eventStatus, deadline, attended, now),
        "CANCELLATION_CLOSED",
        "Cancellation is closed or event attendance already exists.");
    return new Registration(id, eventId, attendeeId, code, "CANCELLED", registeredAt, now);
  }
}
