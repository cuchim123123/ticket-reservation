package ecms.planning.application;

import java.time.Instant;
import java.util.UUID;

public interface ParticipationImpact {
  int registrations(UUID eid);

  int reservations(UUID sid);

  boolean history(UUID sid);

  void cancelEvent(UUID eid, Instant now);

  void cancelSession(UUID eid, UUID sid, boolean publiclyKnown, Instant now);

  void scheduleChanged(UUID eid, UUID sid, Instant now);
}
