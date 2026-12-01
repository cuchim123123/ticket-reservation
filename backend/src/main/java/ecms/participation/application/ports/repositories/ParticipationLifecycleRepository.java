package ecms.participation.application.ports.repositories;

import java.time.Instant;
import java.util.*;

public interface ParticipationLifecycleRepository {
  void cancelEvent(UUID eid, Instant now);

  void cancelSession(UUID sid, Instant now);

  void noticeEvent(UUID eid, UUID sid, String type, String title, String message, Instant now);

  boolean activeReferences(UUID user);
}
