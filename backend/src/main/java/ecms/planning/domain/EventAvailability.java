package ecms.planning.domain;

import java.time.Instant;
import java.util.Set;

/** Shared by write guards and advisory read projections. */
public record EventAvailability(String status, Instant start, Instant end) {
  public boolean terminal() {
    return Set.of("CANCELLED", "COMPLETED").contains(status);
  }

  public boolean editable(Instant now) {
    return !terminal() && now.isBefore(end);
  }

  public boolean publishable(Instant now) {
    return status.equals("DRAFT") && now.isBefore(start);
  }

  public boolean startable(Instant now) {
    return status.equals("PUBLISHED") && !now.isBefore(start) && now.isBefore(end);
  }

  public boolean completable(Instant now) {
    return Set.of("PUBLISHED", "ONGOING").contains(status) && !now.isBefore(end);
  }

  public boolean cancellable(Instant now) {
    return status.equals("DRAFT") || status.equals("PUBLISHED") && now.isBefore(start);
  }
}
