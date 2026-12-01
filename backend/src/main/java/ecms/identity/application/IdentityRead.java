package ecms.identity.application;

import ecms.shared.*;
import java.util.*;

public interface IdentityRead {
  Map<String, Object> me(Principal principal);

  Page<Map<String, Object>> users(Principal principal, ReadOptions options);

  Map<String, Object> user(Principal principal, UUID id);
}
