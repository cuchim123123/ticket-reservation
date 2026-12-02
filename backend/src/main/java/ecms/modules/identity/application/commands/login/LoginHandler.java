package ecms.modules.identity.application.commands.login;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.identity.application.LoginAttempts;
import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

public final class LoginHandler {
  private final AccountStore store;
  private final PasswordHasher hasher;
  private final LoginAttempts attempts;
  private final String dummyHash;

  public LoginHandler(AccountStore store, PasswordHasher hasher, LoginAttempts attempts) {
    this.store = store;
    this.hasher = hasher;
    this.attempts = attempts;
    this.dummyHash = hasher.encode(UUID.randomUUID().toString());
  }

  public Principal execute(LoginCommand input) {
    attempts.claim(input.email());

    require(
        input.password() != null && input.password().getBytes(StandardCharsets.UTF_8).length <= 72,
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    var account =
        store
            .byEmail(input.email() == null ? "" : input.email().trim().toLowerCase(Locale.ROOT))
            .orElse(null);
    boolean matches =
        hasher.matches(input.password(), account == null ? dummyHash : account.passwordHash());
    require(
        account != null && account.active() && matches,
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    var current = store.find(account.id()).orElseThrow(BusinessFailure::missing);
    require(
        current.active()
            && current.sessionVersion() == account.sessionVersion()
            && current.passwordHash().equals(account.passwordHash()),
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    attempts.succeeded(input.email());
    return new Principal(current.id(), current.sessionVersion());
  }
}
