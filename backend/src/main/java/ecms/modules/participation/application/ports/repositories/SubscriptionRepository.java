package ecms.modules.participation.application.ports.repositories;

import java.time.Instant;
import java.util.UUID;

public interface SubscriptionRepository {
  boolean contains(UUID user, UUID event);

  void subscribe(UUID user, UUID event, Instant since);

  void unsubscribe(UUID user, UUID event);
}
