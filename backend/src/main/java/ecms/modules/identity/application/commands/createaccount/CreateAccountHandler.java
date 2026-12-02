package ecms.modules.identity.application.commands.createaccount;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.modules.identity.domain.entities.Account;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public final class CreateAccountHandler {
  private final AccountStore store;
  private final IdentityAccess identity;
  private final PasswordHasher hasher;
  private final TransactionRunner tx;

  public CreateAccountHandler(
      AccountStore store, IdentityAccess identity, PasswordHasher hasher, TransactionRunner tx) {
    this.store = store;
    this.identity = identity;
    this.hasher = hasher;
    this.tx = tx;
  }

  public UUID execute(CreateAccountCommand input) {
    return tx.required(
        () -> {
          store.lockAdminGuard();
          var actor = identity.lock(input.actor(), List.of());
          require(actor.role() == Role.ADMIN, "FORBIDDEN", "Administrator access required.");

          require(
              input.data().password() != null
                  && input.data().password().length() >= 8
                  && input.data().password().getBytes(StandardCharsets.UTF_8).length <= 72,
              "INVALID_INPUT",
              "Use 8 or more characters, up to 72 UTF-8 bytes.");
          var account =
              new Account(
                  UUID.randomUUID(),
                  input.data().email(),
                  input.data().displayName(),
                  input.data().role(),
                  input.data().active(),
                  hasher.encode(input.data().password()),
                  0);

          store.save(account);
          return account.id();
        });
  }
}
