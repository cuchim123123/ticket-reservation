package ecms.modules.planning.application.commands.publishevent;

import static ecms.modules.planning.application.EventLifecycleObserver.Kind.*;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.EventLifecycleObserver;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.domain.policies.SchedulingPolicy;
import ecms.shared.SessionStatus;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class PublishEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final EventLifecycleObserver observer;
  private final SchedulingPolicy policy;

  public PublishEventHandler(
      PlanningStore store,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy,
      EventLifecycleObserver observer) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
    this.observer = observer;
    this.policy = policy;
  }

  public UUID execute(PublishEventCommand input) {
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

          for (var s : sessions)
            if (s.status() == SessionStatus.SCHEDULED)
              policy.validate(s, s.allocation(), e, store.facts(s, s.allocation(), s.speakers()));
          e.publish(sessions, now);
          for (var s : sessions) {
            s.markPublic(now);
            store.save(s);
          }
          store.save(e);
          observer.accept(
              new EventLifecycleObserver.Change(SCHEDULED, e.id(), e.details().startsAt(), now));
          return input.id();
        });
  }
}
