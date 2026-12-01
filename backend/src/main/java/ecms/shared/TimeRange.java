package ecms.shared;

import static ecms.shared.BusinessFailure.require;

import java.time.Instant;

public record TimeRange(Instant start, Instant end) {
  public TimeRange {
    require(
        start != null && end != null && start.isBefore(end),
        "INVALID_INPUT",
        "End must follow start.");
    require(
        start.getNano() % 1_000_000 == 0 && end.getNano() % 1_000_000 == 0,
        "INVALID_INPUT",
        "Use millisecond date precision.");
  }

  public boolean overlaps(TimeRange other) {
    return start.isBefore(other.end) && other.start.isBefore(end);
  }

  public boolean contains(TimeRange other) {
    return !other.start.isBefore(start) && !other.end.isAfter(end);
  }

  public boolean includes(Instant now) {
    return !now.isBefore(start) && now.isBefore(end);
  }
}
