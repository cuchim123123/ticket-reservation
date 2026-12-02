package ecms.modules.planning.application.commands.createspeaker;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class CreateSpeakerHandler {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;
  private final Clock clock;

  public CreateSpeakerHandler(
      ActorAccess actors, CatalogStore store, TransactionRunner tx, Clock clock) {
    this.actors = actors;
    this.store = store;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(CreateSpeakerCommand input) {
    return tx.required(
        () -> {
          require(
              actors.lock(input.actor(), List.of()) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");

          input.proposal().validate(store.allocated(input.proposal().id(), clock.instant()));
          store.save(input.proposal());
          return input.proposal().id();
        });
  }
}
