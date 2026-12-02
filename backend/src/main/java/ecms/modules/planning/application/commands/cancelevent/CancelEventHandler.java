package ecms.modules.planning.application.commands.cancelevent;

import static ecms.modules.planning.application.EventLifecycleObserver.Kind.*;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.EventLifecycleObserver;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CancelEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final EventLifecycleObserver observer;

  public CancelEventHandler(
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

  public UUID execute(CancelEventCommand input) {
    return tx.required(
        () -> {
          var e = actors.lockOwned(input.actor(), input.id(), store);
          var sessions = store.programme(input.id());
          store.lockAllocations(
              sessions.stream()
                  .filter(s -> s.allocation() != null)
                  .map(s -> s.allocation().roomId())
                  .toList(),
              sessions.stream().flatMap(s -> s.speakers().stream()).toList());
          var now = clock.instant();

          if (e.cancel(now)) {
            for (var s : sessions) {
              s.cancelByEvent();
              store.save(s);
            }
            if (e.publishedAt() != null)
              observer.accept(
                  new EventLifecycleObserver.Change(
                      CANCELLED, e.id(), e.details().startsAt(), now));
            impact.cancelEvent(input.id(), now);
          }
          store.save(e);
          return input.id();
        });
  }
}
