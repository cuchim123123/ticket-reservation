package ecms.planning.application.commands.assignsessionspeakers;

import static ecms.shared.BusinessFailure.require;

import ecms.planning.application.ActorAccess;
import ecms.planning.application.ParticipationImpact;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.planning.domain.policies.SchedulingPolicy;
import ecms.shared.TransactionRunner;
import ecms.shared.Values;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AssignSessionSpeakersHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final SchedulingPolicy policy;

  public AssignSessionSpeakersHandler(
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

  public UUID execute(AssignSessionSpeakersCommand input) {
    return tx.required(
        () -> {
          Values.unique(input.speakerIds());
          var event = actors.lockOwned(input.actor(), input.eventId(), store);
          var session = store.session(input.eventId(), input.sessionId());
          var all = new ArrayList<>(session.speakers());
          all.addAll(input.speakerIds());
          store.lockAllocations(
              session.allocation() == null ? List.of() : List.of(session.allocation().roomId()),
              all);
          var now = clock.instant();
          if (session.allocation() != null)
            policy.validate(
                session,
                session.allocation(),
                event,
                store.facts(session, session.allocation(), input.speakerIds()));
          else
            require(
                store.facts(session, null, input.speakerIds()).speakersActive(),
                "NOT_ELIGIBLE",
                "Choose active speakers.");
          var previous = List.copyOf(session.speakers());
          boolean changed = session.replaceSpeakers(input.speakerIds(), event, now);
          if (changed) store.updateSpeakers(session.id(), previous, session.speakers());
          if (changed && session.publicAt() != null)
            impact.scheduleChanged(input.eventId(), input.sessionId(), now);
          return input.sessionId();
        });
  }
}
