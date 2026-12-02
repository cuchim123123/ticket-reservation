package ecms.modules.participation.application.ports.dao;

import ecms.modules.participation.application.readmodel.InboxPage;
import ecms.shared.Principal;
import java.time.Instant;
import java.util.UUID;

public interface InboxDao {
  record Cursor(Instant createdAt, UUID id) {}

  InboxPage load(Principal actor, boolean unread, int limit, Cursor before);

  long unread(Principal actor);
}
