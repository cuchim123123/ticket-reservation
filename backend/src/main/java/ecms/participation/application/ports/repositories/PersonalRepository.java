package ecms.participation.application.ports.repositories;

import java.time.Instant;
import java.util.*;

public interface PersonalRepository {
  void notice(
      UUID user, UUID eid, UUID sid, String type, String title, String message, Instant now);

  void addBookmark(UUID rid, UUID eid, UUID sid, Instant now);

  void removeBookmark(UUID rid, UUID sid);

  UUID readNotice(UUID id, UUID owner, Instant now);
}
