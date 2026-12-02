package ecms.planning.application.commands.startevent;

import static ecms.planning.application.EventLifecycleObserver.Kind.*;

import ecms.planning.application.ActorAccess;
import ecms.planning.application.EventLifecycleObserver;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class StartEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final EventLifecycleObserver observer;

  public StartEventHandler(
      PlanningStore store,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      EventLifecycleObserver observer) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
    this.observer = observer;
  }

  public UUID execute(StartEventCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.id(), store);
          var now = clock.instant();
          e.start(now);
          store.save(e);
          observer.accept(
              new EventLifecycleObserver.Change(STARTED, e.id(), e.details().startsAt(), now));
          return input.id();
        });
  }
}
