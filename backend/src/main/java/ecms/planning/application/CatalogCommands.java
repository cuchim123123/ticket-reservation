package ecms.planning.application;

import static ecms.shared.BusinessFailure.require;

import ecms.planning.domain.Catalogue.*;
import ecms.shared.*;
import java.time.Clock;
import java.util.*;

public final class CatalogCommands {
  private final ActorAccess actors;
  private final CatalogStore store;
  private final TransactionRunner tx;
  private final Clock clock;

  public CatalogCommands(ActorAccess a, CatalogStore s, TransactionRunner t, Clock c) {
    actors = a;
    store = s;
    tx = t;
    clock = c;
  }

  private void authorize(Principal p) {
    require(
        actors.lock(p, List.of()).equals("ORGANIZER"), "FORBIDDEN", "Organizer access required.");
  }

  public UUID venue(Principal p, Venue proposal, boolean existing) {
    return tx.required(
        () -> {
          authorize(p);
          if (existing) store.venue(proposal.id(), true);
          proposal.validate(store.activeRooms(proposal.id()));
          store.save(proposal);
          return proposal.id();
        });
  }

  public UUID room(Principal p, Room proposal, boolean existing) {
    return tx.required(
        () -> {
          authorize(p);
          var original = existing ? store.room(proposal.id(), false) : null;
          if (original != null)
            require(
                original.venueId().equals(proposal.venueId()),
                "INVALID_INPUT",
                "An existing room’s venue is fixed.");
          var venue = store.venue(proposal.venueId(), true);
          if (existing) store.room(proposal.id(), true);
          proposal.validate(
              original == null ? null : original.venueId(),
              venue.active(),
              store.incompatible(proposal, clock.instant()));
          store.save(proposal);
          return proposal.id();
        });
  }

  public UUID speaker(Principal p, Speaker proposal, boolean existing) {
    return tx.required(
        () -> {
          authorize(p);
          if (existing) store.speaker(proposal.id(), true);
          proposal.validate(store.allocated(proposal.id(), clock.instant()));
          store.save(proposal);
          return proposal.id();
        });
  }

  public UUID editVenue(Principal p, UUID id, java.util.function.UnaryOperator<Venue> change) {
    return tx.required(
        () -> {
          authorize(p);
          var next = change.apply(store.venue(id, true));
          next.validate(store.activeRooms(id));
          store.save(next);
          return id;
        });
  }

  public UUID editRoom(Principal p, UUID id, java.util.function.UnaryOperator<Room> change) {
    return tx.required(
        () -> {
          authorize(p);
          var reference = store.room(id, false);
          var venue = store.venue(reference.venueId(), true);
          var next = change.apply(store.room(id, true));
          next.validate(
              reference.venueId(), venue.active(), store.incompatible(next, clock.instant()));
          store.save(next);
          return id;
        });
  }

  public UUID editSpeaker(Principal p, UUID id, java.util.function.UnaryOperator<Speaker> change) {
    return tx.required(
        () -> {
          authorize(p);
          var next = change.apply(store.speaker(id, true));
          next.validate(store.allocated(id, clock.instant()));
          store.save(next);
          return id;
        });
  }
}
