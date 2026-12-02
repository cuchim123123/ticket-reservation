package ecms.modules.planning.application.commands.schedulesession;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.domain.policies.SchedulingPolicy;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.ArrayList;
import java.util.UUID;

public final class ScheduleSessionHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final SchedulingPolicy policy;

  public ScheduleSessionHandler(
      PlanningStore store,
      ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    this.store = store;
    this.actors = actors;
    this.impact = impact;
    this.tx = tx;
    this.clock = clock;
    this.policy = policy;
  }

  public UUID execute(ScheduleSessionCommand input) {
    return tx.required(
        () -> {
          var event = actors.lockOwned(input.actor(), input.eventId(), store);
          var session = store.session(input.eventId(), input.sessionId());
          var rooms = new ArrayList<UUID>();
          rooms.add(input.proposal().roomId());
          if (session.allocation() != null) rooms.add(session.allocation().roomId());
          store.lockAllocations(rooms, session.speakers());
          var now = clock.instant();
          policy.validate(
              session,
              input.proposal(),
              event,
              store.facts(session, input.proposal(), session.speakers()));
          boolean changed =
              session.schedule(
                  input.proposal(),
                  event,
                  impact.reservations(input.sessionId()),
                  impact.history(input.sessionId()),
                  now);
          store.save(session);
          return input.sessionId();
        });
  }
}
