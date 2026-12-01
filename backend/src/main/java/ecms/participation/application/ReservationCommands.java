package ecms.participation.application;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.domain.*;
import ecms.shared.*;
import java.time.Clock;
import java.util.*;

public final class ReservationCommands {
  private final ParticipationStore store;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final AdmissionPolicy open = new AdmissionPolicy.Open(),
      reserved = new AdmissionPolicy.Reserved();

  public ReservationCommands(
      ParticipationStore s, PlanningFacts p, ActorAccess a, TransactionRunner t, Clock c) {
    store = s;
    planning = p;
    actors = a;
    tx = t;
    clock = c;
  }

  public UUID reserve(Principal p, UUID eid, UUID sid) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ATTENDEE"),
              "FORBIDDEN",
              "Attendee access required.");
          var e = planning.lockEvent(eid);
          var s = planning.session(eid, sid);
          var now = clock.instant();
          if (Set.of("DRAFT", "CANCELLED").contains(e.status()) || s.publicAt() == null)
            throw missing();
          var parent = store.parent(eid, p.id());
          var policy = s.mode().equals("OPEN") ? open : reserved;
          policy.evaluate(
              new AdmissionPolicy.Context(
                  parent != null,
                  e.status(),
                  s.status(),
                  s.start(),
                  s.open(),
                  s.close(),
                  parent != null && store.booking(parent.id(), sid) != null,
                  store.reservations(sid),
                  s.capacity(),
                  parent != null
                      && s.start() != null
                      && store.overlaps(parent.id(), s.start(), s.end()),
                  now));
          var r = Reservation.confirm(eid, parent.id(), sid, now);
          store.save(r);
          store.notice(
              p.id(),
              eid,
              sid,
              "RESERVATION_CONFIRMED",
              "Session reserved",
              "Your session place is confirmed.",
              now);
          return r.id();
        });
  }

  public UUID cancel(Principal p, UUID rid) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ATTENDEE"),
              "FORBIDDEN",
              "Attendee access required.");
          var eid = store.reservation(rid).eventId();
          planning.lockEvent(eid);
          var now = clock.instant();
          var r = store.reservation(rid);
          if (!store.registration(r.registrationId()).attendeeId().equals(p.id())) throw missing();
          if (!r.confirmed()) return rid;
          var s = planning.session(eid, r.sessionId());
          store.save(r.cancel(s.start(), store.sessionAttendance(rid) != null, now));
          store.notice(
              p.id(),
              eid,
              r.sessionId(),
              "RESERVATION_CANCELLED",
              "Reservation cancelled",
              "Your session reservation is cancelled.",
              now);
          return rid;
        });
  }
}
