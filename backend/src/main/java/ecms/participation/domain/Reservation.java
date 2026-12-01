package ecms.participation.domain;

import static ecms.shared.BusinessFailure.require;

import java.time.Instant;
import java.util.UUID;

public record Reservation(
    UUID id,
    UUID eventId,
    UUID registrationId,
    UUID sessionId,
    String status,
    Instant reservedAt,
    Instant cancelledAt) {
  public Reservation {
    require(
        id != null
            && eventId != null
            && registrationId != null
            && sessionId != null
            && reservedAt != null,
        "INVALID_INPUT",
        "Incomplete reservation state.");
    require(
        "CONFIRMED".equals(status) && cancelledAt == null
            || "CANCELLED".equals(status)
                && cancelledAt != null
                && !cancelledAt.isBefore(reservedAt),
        "INVALID_INPUT",
        "Invalid reservation history.");
  }

  public static Reservation confirm(UUID eid, UUID rid, UUID sid, Instant now) {
    return new Reservation(UUID.randomUUID(), eid, rid, sid, "CONFIRMED", now, null);
  }

  public boolean confirmed() {
    return status.equals("CONFIRMED");
  }

  public Reservation cancel(Instant start, boolean attended, Instant now) {
    if (!confirmed()) return this;
    require(
        CancellationEligibility.reservation(start, attended, now),
        "CANCELLATION_CLOSED",
        "Session cancellation is closed.");
    return new Reservation(id, eventId, registrationId, sessionId, "CANCELLED", reservedAt, now);
  }
}
