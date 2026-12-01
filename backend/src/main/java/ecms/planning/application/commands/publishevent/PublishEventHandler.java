package ecms.planning.application.commands.publishevent;

import ecms.planning.application.ActorAccess;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.planning.domain.policies.SchedulingPolicy;
import ecms.shared.SessionStatus;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class PublishEventHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final SchedulingPolicy policy;

  public PublishEventHandler(
      PlanningStore store,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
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
          return input.id();
        });
  }
}
