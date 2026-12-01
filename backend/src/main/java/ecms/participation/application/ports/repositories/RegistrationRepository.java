package ecms.participation.application.ports.repositories;

import ecms.participation.domain.entities.Registration;
import java.util.*;

public interface RegistrationRepository {
  Registration registration(UUID rid);

  Registration parent(UUID eid, UUID attendee);

  Registration byCode(UUID eid, String code);

  int registrations(UUID eid);

  boolean insertIfCodeAvailable(Registration registration);

  void save(Registration registration);

  String attendeeName(UUID registrationId);
}
