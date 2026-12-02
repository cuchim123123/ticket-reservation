package ecms.modules.participation.domain.policies;

import ecms.shared.EventStatus;
import java.time.Instant;

public final class CancellationEligibility {
  private CancellationEligibility() {}

  public static boolean registration(
      EventStatus eventStatus, Instant deadline, boolean attended, Instant now) {
    return eventStatus == EventStatus.PUBLISHED && now.isBefore(deadline) && !attended;
  }

  public static boolean reservation(Instant start, boolean attended, Instant now) {
    return start != null && now.isBefore(start) && !attended;
  }
}
