package ecms.modules.participation.application;

import ecms.shared.Principal;
import ecms.shared.Role;
import java.util.*;

public interface ActorAccess {
  Role current(Principal principal);

  Role lock(Principal principal, List<UUID> subjects);

  /** Locks the actor through transaction completion. Call before acquiring the event lock. */
  default void requireRole(Principal actor, Role required) {
    ecms.shared.BusinessFailure.require(
        lock(actor, List.of()) == required,
        "FORBIDDEN",
        "This operation requires " + required + " access.");
  }
}
