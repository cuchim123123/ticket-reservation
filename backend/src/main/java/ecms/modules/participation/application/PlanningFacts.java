package ecms.modules.participation.application;

import ecms.shared.AdmissionMode;
import ecms.shared.EventStatus;
import ecms.shared.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public interface PlanningFacts {
  record Event(
      UUID id,
      EventStatus status,
      Instant start,
      Instant end,
      int capacity,
      Instant open,
      Instant close,
      Instant deadline) {}

  record Session(
      UUID id,
      UUID eventId,
      SessionStatus status,
      AdmissionMode mode,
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
