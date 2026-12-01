package ecms.planning.application.ports.repositories;

import ecms.planning.application.model.EventCover;
import java.util.UUID;

public interface EventCoverRepository {
  void replace(UUID eventId, EventCover cover);

  void remove(UUID eventId);
}
