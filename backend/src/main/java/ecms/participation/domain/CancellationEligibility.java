package ecms.participation.domain;

import java.time.Instant;

public final class CancellationEligibility {
  private CancellationEligibility() {}

  public static boolean registration(
      String eventStatus, Instant deadline, boolean attended, Instant now) {
    return eventStatus.equals("PUBLISHED") && now.isBefore(deadline) && !attended;
  }

  public static boolean reservation(Instant start, boolean attended, Instant now) {
    return start != null && now.isBefore(start) && !attended;
  }
}
