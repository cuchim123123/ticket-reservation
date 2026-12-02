package ecms.modules.participation.application.commands.joineventwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class JoinEventWaitlistHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final RegistrationRepository registrations;
  private final WaitlistRepository waitlists;
  private final TransactionRunner tx;
  private final Clock clock;

  public JoinEventWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      RegistrationRepository registrations,
      WaitlistRepository waitlists,
      TransactionRunner tx,
      Clock clock) {
    this.actors = actors;
    this.planning = planning;
    this.registrations = registrations;
    this.waitlists = waitlists;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(JoinEventWaitlistCommand input) {

    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var event = planning.lockEvent(input.eventId());
          var now = clock.instant();
          ecms.modules.participation.domain.policies.EventRegistrationEligibility.requireEligible(
              event.status(), event.open(), event.close(), now);
          ecms.modules.participation.domain.policies.EventRegistrationEligibility.requireUnregistered(
              registrations.parent(event.id(), input.actor().id()) != null);
          if (!waitlists.contains(event.id(), null, input.actor().id())) {
            BusinessFailure.require(
                registrations.registrations(event.id()) >= event.capacity(),
                "PLACE_AVAILABLE",
                "A place is available. Register for the event.");
            waitlists.join(event.id(), null, input.actor().id(), now);
          }
          return null;
        });
  }
}
