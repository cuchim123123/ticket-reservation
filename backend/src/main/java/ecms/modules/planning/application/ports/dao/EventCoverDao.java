package ecms.modules.planning.application.ports.dao;

import ecms.modules.planning.application.model.EventCover;
import ecms.shared.Principal;
import java.util.UUID;

public interface EventCoverDao {
  EventCover findVisible(UUID eventId, Principal viewer);
}
