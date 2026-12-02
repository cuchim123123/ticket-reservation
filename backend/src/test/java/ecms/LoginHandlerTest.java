package ecms;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ecms.modules.identity.application.*;
import ecms.modules.identity.application.commands.login.*;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.domain.entities.Account;
import ecms.shared.BusinessFailure;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class LoginHandlerTest {
  @Test
  void failedPasswordsBoundExpensiveWorkAcrossEquivalentAddresses() {
    var clock = new AtomicLong();
    var accounts = mock(AccountStore.class);
    var hasher = mock(PasswordHasher.class);
    var account = new Account(UUID.randomUUID(), "a@example.test", "A", "STAFF", true, "hash", 0);
    when(accounts.byEmail(account.email())).thenReturn(Optional.of(account));
    var handler = new LoginHandler(accounts, hasher, new LoginAttempts(clock::get));
    var input = new LoginCommand(" A@EXAMPLE.TEST ", "incorrect");
    for (int i = 0; i < 10; i++)
      assertEquals(
          "INVALID_CREDENTIALS",
          assertThrows(BusinessFailure.class, () -> handler.execute(input)).code());
    verify(hasher, times(8)).matches("incorrect", "hash");
    clock.set(60_000_000_000L);
    assertThrows(BusinessFailure.class, () -> handler.execute(input));
    verify(hasher, times(9)).matches("incorrect", "hash");
  }
}
