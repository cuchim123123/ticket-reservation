package ecms.modules.planning.domain.valueobjects;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.EventType;
import ecms.shared.TimeRange;
import ecms.shared.Values;
import java.time.*;

public record EventDetails(
    String title,
    String description,
    EventType type,
    String timezone,
    Instant startsAt,
    Instant endsAt,
    int capacity,
    Instant registrationOpensAt,
    Instant registrationClosesAt,
    Instant cancellationDeadline) {
  public EventDetails(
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
    this(
        title,
        description,
        EventType.parse(type),
        timezone,
        startsAt,
        endsAt,
        capacity,
        registrationOpensAt,
        registrationClosesAt,
        cancellationDeadline);
  }

  public EventDetails {
    title = Values.nonblank(title);
    description = description == null ? "" : description;
    require(type != null, "INVALID_INPUT", "Select an event type.");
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
