package ecms.identity.application;

import ecms.shared.BusinessFailure;
import java.util.*;
import java.util.function.LongSupplier;

public final class LoginAttempts {
  private final LongSupplier nanos;
  private final Map<String, Integer> failures = new HashMap<>();
  private long window;
  private int total;

  public LoginAttempts(LongSupplier nanos) {
    this.nanos = nanos;
    window = nanos.getAsLong();
  }

  private String key(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }

  public synchronized void claim(String email) {
    long now = nanos.getAsLong();
    if (now - window >= 60_000_000_000L) {
      window = now;
      total = 0;
      failures.clear();
    }
    var key = key(email);
    BusinessFailure.require(
        total < 120 && failures.getOrDefault(key, 0) < 8,
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    total++;
    failures.merge(key, 1, Integer::sum);
  }

  public synchronized void succeeded(String email) {
    failures.remove(key(email));
  }
}
