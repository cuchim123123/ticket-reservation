package ecms.modules.planning.application.commands.createevent;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.domain.entities.Event;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.util.List;
import java.util.UUID;

public final class CreateEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;

  public CreateEventHandler(PlanningStore store, ActorAccess actors, TransactionRunner tx) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
  }

  public UUID execute(CreateEventCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");
          var event = Event.draft(input.actor().id(), input.details());
          store.save(event);
          return event.id();
        });
  }
}
