package ecms.modules.identity.application.publicapi;

import ecms.shared.Principal;
import ecms.shared.Role;
import java.util.*;

public interface IdentityAccess {
  record Actor(UUID id, Role role, boolean active, long version) {}

  Actor current(Principal principal);

  Actor subject(UUID id);

  Actor lock(Principal principal, List<UUID> subjects);
}
