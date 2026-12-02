package ecms.modules.participation.application.model;

import java.util.List;
import java.util.UUID;

public record RegistrationCreated(UUID id, String code, List<EventScheduleConflict> conflicts) {
  public RegistrationCreated {
    conflicts = List.copyOf(conflicts);
  }
}
