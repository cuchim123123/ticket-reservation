package ecms.modules.participation.application.ports.repositories;

import java.time.Instant;
import java.util.UUID;

public interface EventNoticeRepository {
  void clearPending(UUID event);

  void schedule(UUID event, Instant start, String type, Instant due, Instant usefulUntil);

  void recordTransition(UUID event, String type, Instant now);

  boolean processReminder(Instant now);
}
