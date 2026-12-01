package ecms.planning.domain;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.TimeRange;
import java.time.Instant;
import java.util.UUID;

public record Allocation(
    UUID roomId,
    Instant startsAt,
    Instant endsAt,
    Instant reservationOpensAt,
    Instant reservationClosesAt) {
  public Allocation {
    require(roomId != null, "INVALID_INPUT", "Choose a room.");
    new TimeRange(startsAt, endsAt);
  }

  public TimeRange range() {
    return new TimeRange(startsAt, endsAt);
  }

  public void validate(String mode) {
    if (mode.equals("OPEN"))
      require(
          reservationOpensAt == null && reservationClosesAt == null,
          "INVALID_INPUT",
          "Open sessions have no booking window.");
    else {
      new TimeRange(reservationOpensAt, reservationClosesAt);
      require(
          !reservationClosesAt.isAfter(startsAt),
          "INVALID_INPUT",
          "Reservations close by session start.");
    }
  }
}
