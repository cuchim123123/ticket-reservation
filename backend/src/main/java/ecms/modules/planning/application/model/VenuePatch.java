package ecms.modules.planning.application.model;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.PatchField;

public record VenuePatch(
    PatchField<String> name, PatchField<String> address, PatchField<Boolean> active) {
  public Venue apply(Venue old) {
    return new Venue(
        old.id(), name.or(old.name()), address.or(old.address()), active.or(old.active()));
  }
}
