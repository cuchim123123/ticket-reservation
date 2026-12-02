package ecms.modules.planning.application.ports.repositories;

import ecms.modules.planning.application.model.EventCover;
import java.util.UUID;

public interface EventCoverRepository {
  void replace(UUID eventId, EventCover cover);

  void remove(UUID eventId);
}
