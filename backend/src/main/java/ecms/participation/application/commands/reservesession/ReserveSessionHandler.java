package ecms.participation.application.commands.reservesession;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.application.ports.repositories.ReservationRepository;
import ecms.participation.domain.entities.Reservation;
import ecms.participation.domain.policies.AdmissionPolicy;
import ecms.shared.AdmissionMode;
import ecms.shared.EventStatus;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;

public final class ReserveSessionHandler {
  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;
  private final PersonalRepository personalRecords;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public ReserveSessionHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      PersonalRepository personalRecords,
      PlanningFacts planning,
      ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    this.registrations = registrations;
    this.reservations = reservations;
    this.personalRecords = personalRecords;
    this.planning = planning;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(ReserveSessionCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var e = planning.lockEvent(input.eventId());
          var s = planning.session(input.eventId(), input.sessionId());
          var now = clock.instant();
          if (Set.of(EventStatus.DRAFT, EventStatus.CANCELLED).contains(e.status())
              || s.publicAt() == null) throw missing();
          var parent = registrations.parent(input.eventId(), input.actor().id());
          var policy =
              s.mode() == AdmissionMode.OPEN
                  ? new AdmissionPolicy.Open()
                  : new AdmissionPolicy.Reserved();
          policy.evaluate(
              new AdmissionPolicy.Context(
                  parent != null,
                  e.status(),
                  s.status(),
                  s.start(),
                  s.open(),
                  s.close(),
                  parent != null && reservations.booking(parent.id(), input.sessionId()) != null,
                  reservations.reservations(input.sessionId()),
                  s.capacity(),
                  parent != null
                      && s.start() != null
                      && reservations.overlaps(parent.id(), s.start(), s.end()),
                  now));
          var r = Reservation.confirm(input.eventId(), parent.id(), input.sessionId(), now);
          reservations.save(r);
          personalRecords.notice(
              input.actor().id(),
              input.eventId(),
              input.sessionId(),
              "RESERVATION_CONFIRMED",
              "Session reserved",
              "Your session place is confirmed.",
              now);
          return r.id();
        });
  }
}
