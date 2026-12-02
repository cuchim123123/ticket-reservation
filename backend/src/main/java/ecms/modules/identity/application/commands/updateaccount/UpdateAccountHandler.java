package ecms.modules.identity.application.commands.updateaccount;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.identity.application.ActiveReferences;
import ecms.modules.identity.application.model.AccountData;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.shared.BusinessFailure;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.util.List;
import java.util.UUID;

public final class UpdateAccountHandler {
  private final AccountStore store;
  private final IdentityAccess identity;
  private final ActiveReferences references;
  private final TransactionRunner tx;

  public UpdateAccountHandler(
      AccountStore store,
      IdentityAccess identity,
      ActiveReferences references,
      TransactionRunner tx) {
    this.store = store;
    this.identity = identity;
    this.references = references;
    this.tx = tx;
  }

  public UUID execute(UpdateAccountCommand input) {
    return tx.required(
        () -> {
          store.lockAdminGuard();
          var actor = identity.lock(input.actor(), List.of(input.id()));
          require(actor.role() == Role.ADMIN, "FORBIDDEN", "Administrator access required.");
          var old = store.find(input.id()).orElseThrow(BusinessFailure::missing);
          var data =
              input
                  .change()
                  .apply(
                      new AccountData(
                          old.email(), old.displayName(), old.role().name(), old.active(), null));
          var next =
              old.revise(
                  data.email(),
                  data.displayName(),
                  data.role(),
                  data.active(),
                  store.activeAdmins(),
                  references.exists(input.id()));
          store.save(next);
          return input.id();
        });
  }
}
