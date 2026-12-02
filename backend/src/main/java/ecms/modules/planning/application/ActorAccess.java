package ecms.modules.planning.application;

import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.Principal;
import ecms.shared.Role;
import java.util.*;

public interface ActorAccess {
  Role current(Principal principal);

  Role lock(Principal principal, List<UUID> subjects);

  default ecms.modules.planning.domain.entities.Event lockOwned(
      Principal actor, UUID eventId, PlanningStore store) {
    ecms.shared.BusinessFailure.require(
        lock(actor, List.of()) == Role.ORGANIZER, "FORBIDDEN", "Organizer access required.");
    var event = store.lockEvent(eventId);
    event.requireOwner(actor.id());
    return event;
  }
}
