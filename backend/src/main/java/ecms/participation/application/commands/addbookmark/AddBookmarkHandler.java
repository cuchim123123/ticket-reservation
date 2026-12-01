package ecms.participation.application.commands.addbookmark;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.shared.Role;
import ecms.shared.SessionStatus;
import ecms.shared.TransactionRunner;
import java.time.Clock;

public final class AddBookmarkHandler {
  private final RegistrationRepository registrations;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public AddBookmarkHandler(
      RegistrationRepository registrations,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    this.registrations = registrations;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(AddBookmarkCommand input) {
    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var eid = registrations.registration(input.registrationId()).eventId();
          planning.lockEvent(eid);
          var r = registrations.registration(input.registrationId());
          var s = planning.session(eid, input.sessionId());
          if (!r.attendeeId().equals(input.actor().id())) throw missing();
          require(
              r.confirmed() && s.publicAt() != null && s.status() == SessionStatus.SCHEDULED,
              "NOT_ELIGIBLE",
              "A confirmed registration and available public session are required.");
          personalRecords.addBookmark(
              input.registrationId(), eid, input.sessionId(), clock.instant());
          return null;
        });
  }
}
