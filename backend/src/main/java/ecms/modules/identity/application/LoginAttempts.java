package ecms.modules.identity.application;

import ecms.shared.BusinessFailure;
import java.util.*;
import java.util.function.LongSupplier;

public final class LoginAttempts {
  private final LongSupplier nanos;
  private final Map<String, Integer> failures = new HashMap<>();
  private final long windowNanos;
  private final int globalLimit;
  private final int accountLimit;
  private long window;
  private int total;

  public LoginAttempts(LongSupplier nanos) {
    this(nanos, java.time.Duration.ofMinutes(1), 120, 8);
  }

  public LoginAttempts(
      LongSupplier nanos, java.time.Duration duration, int globalLimit, int accountLimit) {
    this.nanos = nanos;
    windowNanos = duration.toNanos();
    this.globalLimit = globalLimit;
    this.accountLimit = accountLimit;
    window = nanos.getAsLong();
  }

  private String key(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }

  public synchronized void claim(String email) {
    long now = nanos.getAsLong();
    if (now - window >= windowNanos) {
      window = now;
      total = 0;
      failures.clear();
    }
    var key = key(email);
    BusinessFailure.require(
        total < globalLimit && failures.getOrDefault(key, 0) < accountLimit,
        "INVALID_CREDENTIALS",
        "Invalid email or password.");
    total++;
    failures.merge(key, 1, Integer::sum);
  }

  public synchronized void succeeded(String email) {
    failures.remove(key(email));
  }
}
