package ecms.modules.planning.application.commands.updatesession;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class UpdateSessionHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;

  public UpdateSessionHandler(
      PlanningStore store,
      ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    this.store = store;
    this.actors = actors;
    this.impact = impact;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(UpdateSessionCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.eventId(), store);
          var s = store.session(input.eventId(), input.sessionId());
          if (s.allocation() != null)
            store.lockAllocations(List.of(s.allocation().roomId()), List.of());
          s.revise(
              input.change().apply(s.details()),
              e,
              impact.reservations(input.sessionId()),
              s.allocation() == null
                  ? Integer.MAX_VALUE
                  : store.roomCapacity(s.allocation().roomId()),
              clock.instant());
          store.save(s);
          return input.sessionId();
        });
  }
}
