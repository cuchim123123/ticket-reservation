package ecms.participation.application.commands.registerforevent;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.model.RegistrationCreated;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.application.ports.repositories.WaitlistRepository;
import ecms.participation.domain.entities.Registration;
import ecms.participation.domain.policies.EventRegistrationEligibility;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.function.Supplier;

public final class RegisterForEventHandler {
  private final RegistrationRepository registrations;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final Supplier<String> codes;
  private final WaitlistRepository waitlists;

  public RegisterForEventHandler(
      RegistrationRepository registrations,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      Supplier<String> codes,
      WaitlistRepository waitlists) {
    this.registrations = registrations;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
    this.codes = codes;
    this.waitlists = waitlists;
  }

  public RegistrationCreated execute(RegisterForEventCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var event = planning.lockEvent(input.eventId());
          var now = clock.instant();
          EventRegistrationEligibility.requireEligible(
              event.status(), event.open(), event.close(), now);
          EventRegistrationEligibility.requireUnregistered(
              registrations.parent(event.id(), input.actor().id()) != null);
          require(
              registrations.registrations(input.eventId()) < event.capacity(),
              "EVENT_FULL",
              "This event has reached capacity.");
          var r = allocateCode(event.id(), input.actor().id(), now);
          waitlists.clearForAttendee(event.id(), input.actor().id());
          personalRecords.notice(
              input.actor().id(),
              input.eventId(),
              null,
              "REGISTRATION_CONFIRMED",
              "You’re registered",
              "Your event place is confirmed. Your code is available in My registrations.",
              now);
          return new RegistrationCreated(r.id(), r.code());
        });
  }

  private Registration allocateCode(
      java.util.UUID eventId, java.util.UUID attendeeId, java.time.Instant now) {
    for (int attempt = 0; attempt < 8; attempt++) {
      var registration = Registration.confirm(eventId, attendeeId, codes.get(), now);
      if (registrations.insertIfCodeAvailable(registration)) return registration;
    }
    throw new ecms.shared.BusinessFailure(
        "TEMPORARILY_UNAVAILABLE", "A registration code could not be allocated. Try again.");
  }
}
