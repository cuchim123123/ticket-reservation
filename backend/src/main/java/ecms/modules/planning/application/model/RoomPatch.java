package ecms.modules.planning.application.model;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.PatchField;
import java.util.UUID;

public record RoomPatch(
    PatchField<UUID> venueId,
    PatchField<String> name,
    PatchField<Integer> capacity,
    PatchField<Boolean> active) {
  public Room apply(Room old) {
    return new Room(
        old.id(),
        venueId.or(old.venueId()),
        name.or(old.name()),
        capacity.or(old.capacity()),
        active.or(old.active()));
  }
}
