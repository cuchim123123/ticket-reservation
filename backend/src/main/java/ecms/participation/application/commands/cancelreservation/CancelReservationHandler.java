package ecms.participation.application.commands.cancelreservation;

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

public final class CancelReservationHandler {
  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;
  private final AttendanceRepository attendanceRecords;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CancelReservationHandler(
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

  public UUID execute(CancelReservationCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var eid = reservations.reservation(input.reservationId()).eventId();
          planning.lockEvent(eid);
          var now = clock.instant();
          var r = reservations.reservation(input.reservationId());
          if (!registrations
              .registration(r.registrationId())
              .attendeeId()
              .equals(input.actor().id())) throw missing();
          if (!r.confirmed()) return input.reservationId();
          var s = planning.session(eid, r.sessionId());
          reservations.save(
              r.cancel(
                  s.start(),
                  attendanceRecords.sessionAttendance(input.reservationId()) != null,
                  now));
          personalRecords.notice(
              input.actor().id(),
              eid,
              r.sessionId(),
              "RESERVATION_CANCELLED",
              "Reservation cancelled",
              "Your session reservation is cancelled.",
              now);
          return input.reservationId();
        });
  }
}
