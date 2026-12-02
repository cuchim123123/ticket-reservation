package ecms.bootstrap;

import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.domain.entities.Account;
import ecms.shared.TransactionRunner;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "ecms.bootstrap.email")
public class BootstrapAdmin implements ApplicationRunner {
  private final AccountStore store;
  private final PasswordHasher hasher;
  private final TransactionRunner tx;
  private final String email, password;

  public BootstrapAdmin(
      AccountStore s,
      PasswordHasher h,
      TransactionRunner t,
      @Value("${ecms.bootstrap.email}") String e,
      @Value("${ecms.bootstrap.password}") String p) {
    store = s;
    hasher = h;
    tx = t;
    email = e;
    password = p;
  }

  public void run(ApplicationArguments args) {
    ecms.shared.BusinessFailure.require(
        password.length() >= 8
            && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
        "INVALID_INPUT",
        "Use a bootstrap password of 8 or more characters, up to 72 UTF-8 bytes.");
    tx.required(
        () -> {
          store.lockAdminGuard();
          if (store.activeAdmins() == 0)
            store.save(
                new Account(
                    UUID.randomUUID(),
                    email,
                    "Administrator",
                    "ADMIN",
                    true,
                    hasher.encode(password),
                    0));
          return null;
        });
  }
}
