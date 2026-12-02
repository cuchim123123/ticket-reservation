package ecms.modules.participation.application.ports.repositories;

import ecms.modules.participation.domain.entities.Reservation;
import java.time.Instant;
import java.util.*;

public interface ReservationRepository {
  Reservation reservation(UUID rid);

  Reservation booking(UUID registration, UUID session);

  int reservations(UUID sid);

  boolean history(UUID sid);

  boolean overlaps(UUID attendeeId, Instant start, Instant end);

  void save(Reservation reservation);

  void cancelChildren(UUID registration, Instant now);
}
