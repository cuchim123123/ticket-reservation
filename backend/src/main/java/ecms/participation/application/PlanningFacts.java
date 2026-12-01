package ecms.participation.application;

import java.time.Instant;
import java.util.UUID;

public interface PlanningFacts {
  record Event(
      UUID id,
      String status,
      Instant start,
      Instant end,
      int capacity,
      Instant open,
      Instant close,
      Instant deadline) {}

  record Session(
      UUID id,
      UUID eventId,
      String status,
      String mode,
      Instant start,
      Instant end,
      int capacity,
      Instant open,
      Instant close,
      Instant publicAt) {}

  Event lockEvent(UUID eid);

  Session session(UUID eid, UUID sid);

  boolean assigned(UUID eid, UUID user);
}
