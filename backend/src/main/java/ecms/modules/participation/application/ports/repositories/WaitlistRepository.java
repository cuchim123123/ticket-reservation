package ecms.modules.participation.application.ports.repositories;

import java.time.Instant;
import java.util.UUID;

public interface WaitlistRepository {
  boolean contains(UUID eventId, UUID sessionId, UUID attendeeId);

  void join(UUID eventId, UUID sessionId, UUID attendeeId, Instant now);

  void leave(UUID eventId, UUID sessionId, UUID attendeeId);

  void clearForAttendee(UUID eventId, UUID attendeeId);
}
