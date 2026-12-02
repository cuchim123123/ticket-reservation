package ecms.modules.participation.application.ports.repositories;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface InboxRepository {
  void markRead(UUID user, List<UUID> ids, Instant at);

  void markAllRead(UUID user, Instant at);
}
