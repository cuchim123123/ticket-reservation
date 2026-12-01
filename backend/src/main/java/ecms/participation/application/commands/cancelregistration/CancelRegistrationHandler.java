package ecms.participation.application.commands.cancelregistration;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.ports.repositories.AttendanceRepository;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.application.ports.repositories.ReservationRepository;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CancelRegistrationHandler {
  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;
  private final AttendanceRepository attendanceRecords;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CancelRegistrationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendanceRecords,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    this.registrations = registrations;
    this.reservations = reservations;
    this.attendanceRecords = attendanceRecords;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(CancelRegistrationCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var eventId = registrations.registration(input.registrationId()).eventId();
          var event = planning.lockEvent(eventId);
          var now = clock.instant();
          var r = registrations.registration(input.registrationId());
          if (!r.attendeeId().equals(input.actor().id())) throw missing();
          if (!r.confirmed()) return input.registrationId();
          var cancelled =
              r.cancel(
                  event.deadline(),
                  event.status(),
                  attendanceRecords.eventAttendance(input.registrationId()) != null,
                  now);
          registrations.save(cancelled);
          reservations.cancelChildren(input.registrationId(), now);
          personalRecords.notice(
              input.actor().id(),
              eventId,
              null,
              "REGISTRATION_CANCELLED",
              "Registration cancelled",
              "Your registration and active reservations are cancelled.",
              now);
          return input.registrationId();
        });
  }
}
