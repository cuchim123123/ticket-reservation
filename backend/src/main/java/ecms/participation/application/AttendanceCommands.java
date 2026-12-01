package ecms.participation.application;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.domain.AttendancePolicy;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class AttendanceCommands {
  public record Result(
      String outcome,
      Instant checkedInAt,
      String displayName,
      UUID registrationId,
      UUID reservationId) {}

  private final ParticipationStore store;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final AttendancePolicy policy = new AttendancePolicy();

  public AttendanceCommands(
      ParticipationStore s, PlanningFacts p, ActorAccess a, TransactionRunner t, Clock c) {
    store = s;
    planning = p;
    actors = a;
    tx = t;
    clock = c;
  }

  public Result checkIn(Principal p, UUID eid, UUID sid, String code) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("STAFF"),
              "FORBIDDEN",
              "Event staff access required.");
          var e = planning.lockEvent(eid);
          if (!planning.assigned(eid, p.id())) throw missing();
          var now = clock.instant();
          var r = store.byCode(eid, code == null ? "" : code.trim());
          require(
              r != null && r.confirmed(),
              "INVALID_CODE",
              "This code has no confirmed registration for the selected event.");
          UUID reservationId = null;
          var attendance = store.eventAttendance(r.id());
          if (sid != null) {
            var s = planning.session(eid, sid);
            require(
                s.status().equals("SCHEDULED") && s.mode().equals("RESERVATION_REQUIRED"),
                "NOT_ELIGIBLE",
                "Select a scheduled reserved session.");
            var booking = store.booking(r.id(), sid);
            require(
                booking != null,
                "NOT_ELIGIBLE",
                "No confirmed reservation exists for this session.");
            require(attendance != null, "EVENT_CHECK_IN_REQUIRED", "Record event check-in first.");
            reservationId = booking.id();
            attendance = store.sessionAttendance(reservationId);
            if (attendance == null) {
              policy.firstEntry(e.status(), s.start(), s.end(), now);
              store.sessionCheckIn(reservationId, p.id(), now);
            }
          } else if (attendance == null) {
            policy.firstEntry(e.status(), e.start(), e.end(), now);
            store.eventCheckIn(r.id(), p.id(), now);
          }
          return new Result(
              attendance == null ? "RECORDED" : "EXISTING",
              attendance == null ? now : attendance.checkedInAt(),
              store.attendeeName(r.id()),
              r.id(),
              reservationId);
        });
  }
}
