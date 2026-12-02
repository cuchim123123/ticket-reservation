package ecms.modules.planning.application;

import java.time.Instant;
import java.util.UUID;

@FunctionalInterface
public interface EventLifecycleObserver {
  enum Kind {
    SCHEDULED,
    STARTED,
    CANCELLED
  }

  record Change(Kind kind, UUID eventId, Instant startsAt, Instant occurredAt) {}

  void accept(Change change);
}
