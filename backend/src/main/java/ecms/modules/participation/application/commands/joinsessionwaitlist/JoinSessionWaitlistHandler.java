package ecms.modules.participation.application.commands.joinsessionwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class JoinSessionWaitlistHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final SessionAdmissionFacts admission;
  private final WaitlistRepository waitlists;
  private final TransactionRunner tx;
  private final Clock clock;

  public JoinSessionWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      SessionAdmissionFacts admission,
      WaitlistRepository waitlists,
      TransactionRunner tx,
      Clock clock) {
    this.actors = actors;
    this.planning = planning;
    this.admission = admission;
    this.waitlists = waitlists;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(JoinSessionWaitlistCommand input) {

    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var event = planning.lockEvent(input.eventId());
          var session = planning.session(event.id(), input.sessionId());
          var now = clock.instant();
          var context = admission.read(event, session, input.actor().id(), now).context();
          BusinessFailure.require(
              session.mode() == AdmissionMode.RESERVATION_REQUIRED,
              "NOT_ELIGIBLE",
              "Open sessions do not accept waitlists.");
          var policy = new ecms.modules.participation.domain.policies.AdmissionPolicy.Reserved();
          policy.requireEligibility(context);
          policy.requireNoOverlap(context);
          if (!waitlists.contains(event.id(), session.id(), input.actor().id())) {
            BusinessFailure.require(
                context.count() >= context.capacity(),
                "PLACE_AVAILABLE",
                "A place is available. Reserve the session.");
            waitlists.join(event.id(), session.id(), input.actor().id(), now);
          }
          return null;
        });
  }
}
