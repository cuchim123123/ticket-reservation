package ecms.modules.planning.application.commands.updateroom;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class UpdateRoomHandler {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;
  private final Clock clock;

  public UpdateRoomHandler(
      ActorAccess actors, CatalogStore store, TransactionRunner tx, Clock clock) {
    this.actors = actors;
    this.store = store;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(UpdateRoomCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");
          var reference = store.room(input.id(), false);
          var venue = store.venue(reference.venueId(), true);
          var next = input.change().apply(store.room(input.id(), true));
          next.validate(
              reference.venueId(), venue.active(), store.incompatible(next, clock.instant()));
          store.save(next);
          return input.id();
        });
  }
}
