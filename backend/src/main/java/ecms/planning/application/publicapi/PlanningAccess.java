package ecms.planning.application.publicapi;

import java.time.Instant;
import java.util.UUID;

public interface PlanningAccess {
  record EventFacts(
      UUID id,
      String status,
      Instant start,
      Instant end,
      int capacity,
      Instant open,
      Instant close,
      Instant deadline) {}

  record SessionFacts(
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

  EventFacts lockEvent(UUID id);

  SessionFacts session(UUID eid, UUID sid);

  boolean assigned(UUID eid, UUID staff);

  boolean activeReferences(UUID user);
}
