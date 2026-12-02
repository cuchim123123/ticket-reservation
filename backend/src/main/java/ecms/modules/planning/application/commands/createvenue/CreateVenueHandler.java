package ecms.modules.planning.application.commands.createvenue;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.util.List;
import java.util.UUID;

public final class CreateVenueHandler {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;

  public CreateVenueHandler(ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    this.actors = actors;
    this.store = store;
    this.tx = tx;
  }

  public UUID execute(CreateVenueCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");

          input.proposal().validate(store.activeRooms(input.proposal().id()));
          store.save(input.proposal());
          return input.proposal().id();
        });
  }
}
