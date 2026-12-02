package ecms.modules.identity.application.commands.updateprofile;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.identity.application.LoginAttempts;
import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.shared.BusinessFailure;
import ecms.shared.TransactionRunner;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class UpdateProfileHandler {
  public record Result(boolean signInRequired) {}

  private final AccountStore accounts;
  private final IdentityAccess identity;
  private final PasswordHasher passwords;
  private final LoginAttempts attempts;
  private final TransactionRunner tx;

  public UpdateProfileHandler(
      AccountStore accounts,
      IdentityAccess identity,
      PasswordHasher passwords,
      LoginAttempts attempts,
      TransactionRunner tx) {
    this.accounts = accounts;
    this.identity = identity;
    this.passwords = passwords;
    this.attempts = attempts;
    this.tx = tx;
  }

  public Result execute(UpdateProfileCommand input) {
    return tx.required(
        () -> {
          var actor = identity.lock(input.actor(), List.of());
          var account = accounts.find(actor.id()).orElseThrow(BusinessFailure::missing);
          var updated = account.updateProfile(input.displayName(), input.email());
          boolean emailChanged = !updated.email().equals(account.email());
          if (emailChanged) {
            attempts.claim(account.email());
            String password = input.currentPassword();
            require(
                password != null
                    && password.getBytes(StandardCharsets.UTF_8).length <= 72
                    && passwords.matches(password, account.passwordHash()),
                "INVALID_CURRENT_PASSWORD",
                "Enter your current password to change your email.");
            attempts.succeeded(account.email());
          }
          accounts.save(updated);
          return new Result(emailChanged);
        });
  }
}
