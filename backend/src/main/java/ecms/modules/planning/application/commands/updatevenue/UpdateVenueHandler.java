package ecms.modules.planning.application.commands.updatevenue;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.util.List;
import java.util.UUID;

public final class UpdateVenueHandler {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;

  public UpdateVenueHandler(ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    this.actors = actors;
    this.store = store;
    this.tx = tx;
  }

  public UUID execute(UpdateVenueCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");
          var next = input.change().apply(store.venue(input.id(), true));
          next.validate(store.activeRooms(input.id()));
          store.save(next);
          return input.id();
        });
  }
}
