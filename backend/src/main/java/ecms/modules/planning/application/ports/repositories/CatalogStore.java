package ecms.modules.planning.application.ports.repositories;

import ecms.modules.planning.domain.entities.Catalogue.*;
import java.time.Instant;
import java.util.UUID;

public interface CatalogStore {
  Venue venue(UUID id, boolean lock);

  Room room(UUID id, boolean lock);

  Speaker speaker(UUID id, boolean lock);

  boolean activeRooms(UUID venue);

  boolean incompatible(Room room, Instant now);

  boolean allocated(UUID speaker, Instant now);

  void save(Venue venue);

  void save(Room room);

  void save(Speaker speaker);
}
