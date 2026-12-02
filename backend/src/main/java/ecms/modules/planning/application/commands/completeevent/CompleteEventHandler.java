package ecms.modules.planning.application.commands.completeevent;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CompleteEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CompleteEventHandler(
      PlanningStore store, ActorAccess actors, TransactionRunner tx, Clock clock) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(CompleteEventCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.id(), store);
          var now = clock.instant();
          e.complete(now);
          store.save(e);
          return input.id();
        });
  }
}
