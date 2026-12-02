package ecms.modules.participation.domain.policies;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.EventStatus;
import ecms.shared.Values;
import java.time.Instant;

public final class AttendancePolicy {
  private static final java.time.Duration EARLY_CHECK_IN = java.time.Duration.ofMinutes(30);

  public void firstEntry(EventStatus eventStatus, Instant start, Instant end, Instant now) {
    require(
        java.util.Set.of(EventStatus.PUBLISHED, EventStatus.ONGOING).contains(eventStatus),
        "INVALID_STATE",
        "New attendance requires a published or ongoing event.");
    Values.window(now, start.minus(EARLY_CHECK_IN), end, "CHECK_IN_WINDOW_CLOSED");
  }
}
