package ecms.modules.planning.application.commands.cancelsession;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class CancelSessionHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;

  public CancelSessionHandler(
      PlanningStore store,
      ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    this.store = store;
    this.actors = actors;
    this.impact = impact;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(CancelSessionCommand input) {
    return tx.required(
        () -> {
          var event = actors.lockOwned(input.actor(), input.eventId(), store);
          var session = store.session(input.eventId(), input.sessionId());
          store.lockAllocations(
              session.allocation() == null ? List.of() : List.of(session.allocation().roomId()),
              session.speakers());
          var now = clock.instant();
          if (session.cancel(event, now)) {
            store.save(session);
            impact.cancelSession(
                input.eventId(), input.sessionId(), session.publicAt() != null, now);
          }
          return input.sessionId();
        });
  }
}
