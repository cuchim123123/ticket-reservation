package ecms.participation.application;

import ecms.shared.Principal;
import java.util.*;

public interface ActorAccess {
  String current(Principal principal);

  String lock(Principal principal, List<UUID> subjects);
}
