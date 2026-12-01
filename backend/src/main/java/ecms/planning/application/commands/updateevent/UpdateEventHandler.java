package ecms.planning.application.commands.updateevent;

import ecms.planning.application.ActorAccess;
import ecms.planning.application.ParticipationImpact;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class UpdateEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;

  public UpdateEventHandler(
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

  public UUID execute(UpdateEventCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.id(), store);
          e.revise(
              input.change().apply(e.details()),
              impact.registrations(input.id()),
              store.programme(input.id()),
              clock.instant());
          store.save(e);
          return input.id();
        });
  }
}
