package ecms.modules.participation.application.commands.reservesession;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.SessionAdmissionFacts;
import ecms.modules.participation.application.ports.repositories.ReservationRepository;
import ecms.modules.participation.application.ports.repositories.WaitlistRepository;
import ecms.modules.participation.domain.entities.Reservation;
import ecms.modules.participation.domain.policies.AdmissionPolicy;
import ecms.shared.AdmissionMode;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class ReserveSessionHandler {
  private final SessionAdmissionFacts admissionFacts;
  private final WaitlistRepository waitlists;
  private final ReservationRepository reservations;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public ReserveSessionHandler(
      SessionAdmissionFacts admissionFacts,
      WaitlistRepository waitlists,
      ReservationRepository reservations,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    this.admissionFacts = admissionFacts;
    this.waitlists = waitlists;
    this.reservations = reservations;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(ReserveSessionCommand input) {
    return tx.required(
        () -> {
          // The actor lock serializes schedule checks across events for this attendee.
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var e = planning.lockEvent(input.eventId());
          var s = planning.session(input.eventId(), input.sessionId());
          var now = clock.instant();
          var admission = admissionFacts.read(e, s, input.actor().id(), now);
          var policy =
              s.mode() == AdmissionMode.OPEN
                  ? new AdmissionPolicy.Open()
                  : new AdmissionPolicy.Reserved();
          policy.evaluate(admission.context());
          var r =
              Reservation.confirm(
                  input.eventId(), admission.registration().id(), input.sessionId(), now);
          reservations.save(r);
          waitlists.leave(e.id(), s.id(), input.actor().id());
          return r.id();
        });
  }
}
