package ecms.modules.participation.application.ports.repositories;

import ecms.modules.participation.application.model.EventScheduleConflict;
import ecms.modules.participation.domain.entities.Registration;
import java.time.Instant;
import java.util.*;

public interface RegistrationRepository {
  Registration registration(UUID rid);

  Registration parent(UUID eid, UUID attendee);

  Registration byCode(UUID eid, String code);

  int registrations(UUID eid);

  List<EventScheduleConflict> overlappingEvents(
      UUID attendeeId, UUID eventId, Instant start, Instant end);

  boolean insertIfCodeAvailable(Registration registration);

  void save(Registration registration);

  String attendeeName(UUID registrationId);
}
