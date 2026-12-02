package ecms.modules.participation.domain.policies;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.EventStatus;
import ecms.shared.Values;
import java.time.Instant;

public final class EventRegistrationEligibility {
  private EventRegistrationEligibility() {}

  public static void requireEligible(EventStatus status, Instant open, Instant close, Instant now) {
    if (status == EventStatus.DRAFT || status == EventStatus.CANCELLED) throw missing();
    require(
        status == EventStatus.PUBLISHED,
        "NOT_ELIGIBLE",
        "This event is not accepting registrations.");
    Values.window(now, open, close, "REGISTRATION_CLOSED");
  }

  public static void requireUnregistered(boolean alreadyRegistered) {
    require(!alreadyRegistered, "ALREADY_REGISTERED", "You are already registered.");
  }
}
