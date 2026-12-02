package ecms.modules.identity.application;

import java.util.UUID;

public interface ActiveReferences {
  boolean exists(UUID userId);
}
