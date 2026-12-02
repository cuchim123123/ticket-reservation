package ecms.modules.planning.application.model;

import ecms.modules.planning.domain.valueobjects.EventDetails;
import ecms.shared.PatchField;
import java.time.Instant;

public record EventDetailsPatch(
    PatchField<String> title,
    PatchField<String> description,
    PatchField<String> type,
    PatchField<String> timezone,
    PatchField<Instant> startsAt,
    PatchField<Instant> endsAt,
    PatchField<Integer> capacity,
    PatchField<Instant> registrationOpensAt,
    PatchField<Instant> registrationClosesAt,
    PatchField<Instant> cancellationDeadline) {
  public EventDetails apply(EventDetails old) {
    return new EventDetails(
        title.or(old.title()),
        description.or(old.description()),
        type.or(old.type().name()),
        timezone.or(old.timezone()),
        startsAt.or(old.startsAt()),
        endsAt.or(old.endsAt()),
        capacity.or(old.capacity()),
        registrationOpensAt.or(old.registrationOpensAt()),
        registrationClosesAt.or(old.registrationClosesAt()),
        cancellationDeadline.or(old.cancellationDeadline()));
  }
}
