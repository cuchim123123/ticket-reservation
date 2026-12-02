package ecms.modules.identity.application.model;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.PatchField;

public record AccountDataPatch(
    PatchField<String> email,
    PatchField<String> displayName,
    PatchField<String> role,
    PatchField<Boolean> active) {
  public AccountData apply(AccountData old) {
    return new AccountData(
        email.or(old.email()),
        displayName.or(old.displayName()),
        role.or(old.role()),
        active.or(old.active()),
        old.password());
  }
}
