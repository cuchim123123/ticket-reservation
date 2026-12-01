package ecms.planning.application.commands.createsession;

import ecms.planning.application.ActorAccess;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.planning.domain.entities.Session;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CreateSessionHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CreateSessionHandler(
      PlanningStore store, ActorAccess actors, TransactionRunner tx, Clock clock) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(CreateSessionCommand input) {
    return tx.required(
        () -> {
          var event = actors.lockOwned(input.actor(), input.eventId(), store);

          event.requireEditable(clock.instant());
          var session = Session.draft(input.eventId(), input.details());

          store.save(session);
          return session.id();
        });
  }
}
