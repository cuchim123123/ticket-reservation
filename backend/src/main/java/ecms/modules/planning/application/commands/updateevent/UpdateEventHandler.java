package ecms.modules.planning.application.commands.updateevent;

import static ecms.modules.planning.application.EventLifecycleObserver.Kind.*;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.EventLifecycleObserver;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class UpdateEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final EventLifecycleObserver observer;

  public UpdateEventHandler(
      PlanningStore store,
      ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      EventLifecycleObserver observer) {
    this.store = store;
    this.actors = actors;
    this.impact = impact;
    this.tx = tx;
    this.clock = clock;
    this.observer = observer;
  }

  public UUID execute(UpdateEventCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.id(), store);
          var oldStart = e.details().startsAt();
          var now = clock.instant();
          e.revise(
              input.change().apply(e.details()),
              impact.registrations(input.id()),
              store.programme(input.id()),
              now);
          store.save(e);
          if (e.status() == ecms.shared.EventStatus.PUBLISHED
              && !oldStart.equals(e.details().startsAt()))
            observer.accept(
                new EventLifecycleObserver.Change(SCHEDULED, e.id(), e.details().startsAt(), now));
          return input.id();
        });
  }
}
