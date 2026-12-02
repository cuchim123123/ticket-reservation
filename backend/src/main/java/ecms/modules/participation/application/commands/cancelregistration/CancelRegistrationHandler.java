package ecms.modules.participation.application.commands.cancelregistration;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.ports.repositories.AttendanceRepository;
import ecms.modules.participation.application.ports.repositories.RegistrationRepository;
import ecms.modules.participation.application.ports.repositories.ReservationRepository;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CancelRegistrationHandler {
  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;
  private final AttendanceRepository attendanceRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CancelRegistrationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendanceRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    this.registrations = registrations;
    this.reservations = reservations;
    this.attendanceRecords = attendanceRecords;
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
          return input.registrationId();
        });
  }
}
