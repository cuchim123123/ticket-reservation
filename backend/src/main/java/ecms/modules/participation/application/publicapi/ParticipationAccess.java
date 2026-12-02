package ecms.modules.participation.application.publicapi;

import java.time.Instant;
import java.util.UUID;

public interface ParticipationAccess {
  int registrations(UUID eid);

  int reservations(UUID sid);

  boolean history(UUID sid);

  boolean activeReferences(UUID user);

  void cancelEvent(UUID eid, Instant now);

  void cancelSession(UUID eid, UUID sid, boolean publiclyKnown, Instant now);
}
