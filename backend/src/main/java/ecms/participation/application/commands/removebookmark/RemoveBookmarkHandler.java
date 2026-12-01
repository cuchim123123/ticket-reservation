package ecms.participation.application.commands.removebookmark;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;

public final class RemoveBookmarkHandler {
  private final RegistrationRepository registrations;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;

  public RemoveBookmarkHandler(
      RegistrationRepository registrations,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx) {
    this.registrations = registrations;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
  }

  public void execute(RemoveBookmarkCommand input) {
    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var eid = registrations.registration(input.registrationId()).eventId();
          planning.lockEvent(eid);
          var r = registrations.registration(input.registrationId());
          var s = planning.session(eid, input.sessionId());
          if (!r.attendeeId().equals(input.actor().id())) throw missing();
          require(
              r.confirmed() && s.publicAt() != null,
              "NOT_ELIGIBLE",
              "A confirmed registration and available public session are required.");
          personalRecords.removeBookmark(input.registrationId(), input.sessionId());
          return null;
        });
  }
}
