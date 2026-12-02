package ecms.modules.participation.domain.policies;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.EventStatus;
import ecms.shared.SessionStatus;
import ecms.shared.Values;
import java.time.Instant;

public interface AdmissionPolicy {
  record Context(
      boolean parent,
      EventStatus eventStatus,
      SessionStatus sessionStatus,
      Instant start,
      Instant open,
      Instant close,
      boolean duplicate,
      int count,
      int capacity,
      boolean overlap,
      Instant now) {}

  void evaluate(Context context);

  final class Open implements AdmissionPolicy {
    public void evaluate(Context c) {
      throw new ecms.shared.BusinessFailure(
          "NOT_ELIGIBLE", "Open sessions do not accept reservations.");
    }
  }

  final class Reserved implements AdmissionPolicy {
    public void evaluate(Context c) {
      requireEligibility(c);
      requireNoOverlap(c);
      require(c.count() < c.capacity(), "SESSION_FULL", "All session places are reserved.");
    }

    public void requireEligibility(Context c) {
      require(
          c.parent()
              && java.util.Set.of(EventStatus.PUBLISHED, EventStatus.ONGOING)
                  .contains(c.eventStatus())
              && c.sessionStatus() == SessionStatus.SCHEDULED
              && c.now().isBefore(c.start()),
          "NOT_ELIGIBLE",
          "A confirmed parent and future scheduled session are required.");
      Values.window(c.now(), c.open(), c.close(), "RESERVATION_CLOSED");
      require(!c.duplicate(), "ALREADY_RESERVED", "You already reserved this session.");
    }

    public void requireNoOverlap(Context c) {
      require(
          !c.overlap(),
          "PERSONAL_SCHEDULE_CONFLICT",
          "This overlaps another reserved session in your schedule.");
    }
  }
}
