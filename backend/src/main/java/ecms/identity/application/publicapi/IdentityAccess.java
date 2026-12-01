package ecms.identity.application.publicapi;

import ecms.shared.Principal;
import java.util.*;

public interface IdentityAccess {
  record Actor(UUID id, String role, boolean active, long version) {}

  Actor current(Principal principal);

  Actor subject(UUID id);

  Actor lock(Principal principal, List<UUID> subjects);
}
