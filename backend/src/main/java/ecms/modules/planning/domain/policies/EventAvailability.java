package ecms.modules.planning.domain.policies;

import ecms.shared.EventStatus;
import java.time.Instant;
import java.util.Set;

/** Shared by write guards and advisory read projections. */
public record EventAvailability(EventStatus status, Instant start, Instant end) {
  public boolean terminal() {
    return Set.of(EventStatus.CANCELLED, EventStatus.COMPLETED).contains(status);
  }

  public boolean editable(Instant now) {
    return !terminal() && now.isBefore(end);
  }

  public boolean publishable(Instant now) {
    return status == EventStatus.DRAFT && now.isBefore(start);
  }

  public boolean startable(Instant now) {
    return status == EventStatus.PUBLISHED && !now.isBefore(start) && now.isBefore(end);
  }

  public boolean completable(Instant now) {
    return Set.of(EventStatus.PUBLISHED, EventStatus.ONGOING).contains(status)
        && !now.isBefore(end);
  }

  public boolean cancellable(Instant now) {
    return status == EventStatus.DRAFT || status == EventStatus.PUBLISHED && now.isBefore(start);
  }
}
