package ecms.participation.application.commands.registerforevent;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.model.RegistrationCreated;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.domain.entities.Registration;
import ecms.shared.EventStatus;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import ecms.shared.Values;
import java.time.Clock;
import java.util.Set;
import java.util.function.Supplier;

public final class RegisterForEventHandler {
  private final RegistrationRepository registrations;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final Supplier<String> codes;

  public RegisterForEventHandler(
      RegistrationRepository registrations,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      Supplier<String> codes) {
    this.registrations = registrations;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
    this.codes = codes;
  }

  public RegistrationCreated execute(RegisterForEventCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var event = planning.lockEvent(input.eventId());
          var now = clock.instant();
          if (Set.of(EventStatus.DRAFT, EventStatus.CANCELLED).contains(event.status()))
            throw missing();
          require(
              event.status() == EventStatus.PUBLISHED,
              "NOT_ELIGIBLE",
              "This event is not accepting registrations.");
          Values.window(now, event.open(), event.close(), "REGISTRATION_CLOSED");
          require(
              registrations.parent(input.eventId(), input.actor().id()) == null,
              "ALREADY_REGISTERED",
              "You are already registered.");
          require(
              registrations.registrations(input.eventId()) < event.capacity(),
              "EVENT_FULL",
              "This event has reached capacity.");
          var r = Registration.confirm(input.eventId(), input.actor().id(), codes.get(), now);
          registrations.save(r);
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
}
