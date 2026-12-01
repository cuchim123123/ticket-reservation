package ecms.identity.application;

import static ecms.shared.BusinessFailure.*;

import ecms.identity.application.publicapi.IdentityAccess;
import ecms.identity.domain.Account;
import ecms.shared.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class AccountCommands {
  public record Input(
      String email, String displayName, String role, boolean active, String password) {}

  private final AccountStore store;
  private final IdentityAccess identity;
  private final ActiveReferences references;
  private final PasswordHasher hasher;
  private final TransactionRunner tx;

  public AccountCommands(
      AccountStore s, IdentityAccess i, ActiveReferences r, PasswordHasher h, TransactionRunner t) {
    store = s;
    identity = i;
    references = r;
    hasher = h;
    tx = t;
  }

  public UUID save(Principal p, UUID id, Input input) {
    return tx.required(
        () -> {
          store.lockAdminGuard();
          var actor = identity.lock(p, id == null ? List.of() : List.of(id));
          require(actor.role().equals("ADMIN"), "FORBIDDEN", "Administrator access required.");
          Account account;
          if (id == null) {
            require(
                input.password() != null
                    && input.password().length() >= 8
                    && input.password().getBytes(StandardCharsets.UTF_8).length <= 72,
                "INVALID_INPUT",
                "Use 8 or more characters, up to 72 UTF-8 bytes.");
            account =
                new Account(
                    UUID.randomUUID(),
                    input.email(),
                    input.displayName(),
                    input.role(),
                    input.active(),
                    hasher.encode(input.password()),
                    0);
          } else {
            var old = store.find(id).orElseThrow(BusinessFailure::missing);
            account =
                old.revise(
                    input.email(),
                    input.displayName(),
                    input.role(),
                    input.active(),
                    store.activeAdmins(),
                    references.exists(id));
          }
          store.save(account);
          return account.id();
        });
  }

  public Principal login(String email, String password) {
    return loginVerified(email, password);
  }

  public UUID edit(Principal p, UUID id, java.util.function.UnaryOperator<Input> change) {
    return tx.required(
        () -> {
          store.lockAdminGuard();
          var actor = identity.lock(p, List.of(id));
          require(actor.role().equals("ADMIN"), "FORBIDDEN", "Administrator access required.");
          var old = store.find(id).orElseThrow(BusinessFailure::missing);
          var input =
              change.apply(
                  new Input(old.email(), old.displayName(), old.role(), old.active(), null));
          var next =
              old.revise(
                  input.email(),
                  input.displayName(),
                  input.role(),
                  input.active(),
                  store.activeAdmins(),
                  references.exists(id));
          store.save(next);
          return id;
        });
  }

  private Principal loginVerified(String email, String password) {
    require(
        password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72,
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    var account =
        store.byEmail(email == null ? "" : email.trim().toLowerCase(Locale.ROOT)).orElse(null);
    require(
        account != null && account.active() && hasher.matches(password, account.passwordHash()),
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    var current = store.find(account.id()).orElseThrow(BusinessFailure::missing);
    require(
        current.active()
            && current.sessionVersion() == account.sessionVersion()
            && current.passwordHash().equals(account.passwordHash()),
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    return new Principal(current.id(), current.sessionVersion());
  }
}
