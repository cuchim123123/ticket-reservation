package ecms.modules.participation.application.commands.checkinsession;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.model.CheckInResult;
import ecms.modules.participation.application.ports.repositories.AttendanceRepository;
import ecms.modules.participation.application.ports.repositories.RegistrationRepository;
import ecms.modules.participation.application.ports.repositories.ReservationRepository;
import ecms.modules.participation.domain.policies.AttendancePolicy;
import ecms.shared.AdmissionMode;
import ecms.shared.Role;
import ecms.shared.SessionStatus;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class CheckInSessionHandler {
  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;
  private final AttendanceRepository attendanceRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public CheckInSessionHandler(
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

  public CheckInResult execute(CheckInSessionCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.STAFF);
          var e = planning.lockEvent(input.eventId());
          if (!planning.assigned(input.eventId(), input.actor().id())) throw missing();
          var now = clock.instant();
          var r =
              registrations.byCode(
                  input.eventId(),
                  ecms.modules.participation.domain.valueobjects.RegistrationCode.forLookup(input.code()));
          require(
              r != null && r.confirmed(),
              "INVALID_CODE",
              "This code has no confirmed registration for the selected event.");
          UUID reservationId = null;
          var attendance = attendanceRecords.eventAttendance(r.id());

          var s = planning.session(input.eventId(), input.sessionId());
          require(
              s.status() == SessionStatus.SCHEDULED
                  && s.mode() == AdmissionMode.RESERVATION_REQUIRED,
              "NOT_ELIGIBLE",
              "Select a scheduled reserved session.");
          var booking = reservations.booking(r.id(), input.sessionId());
          require(
              booking != null, "NOT_ELIGIBLE", "No confirmed reservation exists for this session.");
          require(attendance != null, "EVENT_CHECK_IN_REQUIRED", "Record event check-in first.");
          reservationId = booking.id();
          attendance = attendanceRecords.sessionAttendance(reservationId);
          if (attendance == null) {
            new AttendancePolicy().firstEntry(e.status(), s.start(), s.end(), now);
            attendanceRecords.sessionCheckIn(reservationId, input.actor().id(), now);
          }

          return new CheckInResult(
              attendance == null ? "RECORDED" : "EXISTING",
              attendance == null ? now : attendance.checkedInAt(),
              registrations.attendeeName(r.id()),
              r.id(),
              reservationId);
        });
  }
}
