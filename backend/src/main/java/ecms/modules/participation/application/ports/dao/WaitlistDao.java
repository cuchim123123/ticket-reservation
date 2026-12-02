package ecms.modules.participation.application.ports.dao;

import ecms.modules.participation.application.readmodel.WaitlistCountView;
import ecms.modules.participation.application.readmodel.WaitlistEntryView;
import ecms.shared.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WaitlistDao {
  List<WaitlistEntryView> personalEntries(UUID attendeeId, Instant now);

  List<WaitlistCountView> organizerCounts(Principal actor, UUID eventId, Instant now);
}
