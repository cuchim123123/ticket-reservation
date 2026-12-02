package ecms.modules.planning.application.commands.updatespeaker;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class UpdateSpeakerHandler {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;
  private final Clock clock;

  public UpdateSpeakerHandler(
      ActorAccess actors, CatalogStore store, TransactionRunner tx, Clock clock) {
    this.actors = actors;
    this.store = store;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(UpdateSpeakerCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");
          var next = input.change().apply(store.speaker(input.id(), true));
          next.validate(store.allocated(input.id(), clock.instant()));
          store.save(next);
          return input.id();
        });
  }
}
