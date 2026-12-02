package ecms.modules.participation.application;

import static ecms.shared.BusinessFailure.missing;

import ecms.modules.participation.application.ports.repositories.RegistrationRepository;
import ecms.modules.participation.application.ports.repositories.ReservationRepository;
import ecms.modules.participation.domain.entities.Registration;
import ecms.modules.participation.domain.policies.AdmissionPolicy;
import ecms.shared.EventStatus;
import java.time.Instant;
import java.util.UUID;

public final class SessionAdmissionFacts {
  public record Admission(Registration registration, AdmissionPolicy.Context context) {}

  private final RegistrationRepository registrations;
  private final ReservationRepository reservations;

  public SessionAdmissionFacts(
      RegistrationRepository registrations, ReservationRepository reservations) {
    this.registrations = registrations;
    this.reservations = reservations;
  }

  public Admission read(
      PlanningFacts.Event event, PlanningFacts.Session session, UUID attendee, Instant now) {
    if (event.status() == EventStatus.DRAFT
        || event.status() == EventStatus.CANCELLED
        || session.publicAt() == null) throw missing();
    var parent = registrations.parent(event.id(), attendee);
    var context =
        new AdmissionPolicy.Context(
            parent != null,
            event.status(),
            session.status(),
            session.start(),
            session.open(),
            session.close(),
            parent != null && reservations.booking(parent.id(), session.id()) != null,
            reservations.reservations(session.id()),
            session.capacity(),
            parent != null
                && session.start() != null
                && reservations.overlaps(attendee, session.start(), session.end()),
            now);
    return new Admission(parent, context);
  }
}
