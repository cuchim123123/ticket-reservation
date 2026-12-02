package ecms.modules.planning.application.model;

import ecms.modules.planning.domain.valueobjects.SessionDetails;
import ecms.shared.PatchField;

public record SessionDetailsPatch(
    PatchField<String> title,
    PatchField<String> description,
    PatchField<String> mode,
    PatchField<Integer> capacity) {
  public SessionDetails apply(SessionDetails old) {
    return new SessionDetails(
        title.or(old.title()),
        description.or(old.description()),
        mode.or(old.mode().name()),
        capacity.or(old.capacity()));
  }
}
