package ecms.planning.domain;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.TimeRange;
import ecms.shared.Values;
import java.time.*;
import java.util.Set;

public record EventDetails(
    String title,
    String description,
    String type,
    String timezone,
    Instant startsAt,
    Instant endsAt,
    int capacity,
    Instant registrationOpensAt,
    Instant registrationClosesAt,
    Instant cancellationDeadline) {
  public EventDetails {
    title = Values.nonblank(title);
    description = description == null ? "" : description;
    require(
        type != null
            && Set.of("CONFERENCE", "SEMINAR", "WORKSHOP", "SYMPOSIUM", "MEETING").contains(type),
        "INVALID_INPUT",
        "Select an event type.");
    require(
        timezone != null && ZoneId.getAvailableZoneIds().contains(timezone),
        "INVALID_INPUT",
        "Use an IANA timezone.");
    new TimeRange(startsAt, endsAt);
    Values.capacity(capacity);
    new TimeRange(registrationOpensAt, registrationClosesAt);
    require(
        !registrationClosesAt.isAfter(startsAt)
            && cancellationDeadline != null
            && !cancellationDeadline.isBefore(registrationOpensAt)
            && !cancellationDeadline.isAfter(startsAt),
        "INVALID_INPUT",
        "Registration and cancellation windows must end by event start.");
    require(
        cancellationDeadline.getNano() % 1_000_000 == 0,
        "INVALID_INPUT",
        "Use millisecond date precision.");
  }

  public TimeRange range() {
    return new TimeRange(startsAt, endsAt);
  }
}
