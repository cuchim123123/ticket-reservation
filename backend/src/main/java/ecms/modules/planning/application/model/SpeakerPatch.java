package ecms.modules.planning.application.model;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.PatchField;

public record SpeakerPatch(
    PatchField<String> name,
    PatchField<String> bio,
    PatchField<String> contactEmail,
    PatchField<Boolean> active) {
  public Speaker apply(Speaker old) {
    return new Speaker(
        old.id(),
        name.or(old.name()),
        bio.or(old.bio()),
        contactEmail.or(old.contactEmail()),
        active.or(old.active()));
  }
}
