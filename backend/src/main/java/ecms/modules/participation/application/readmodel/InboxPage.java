package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InboxPage(List<Item> items, String nextCursor, boolean hasMore, long unreadCount) {
  public record Item(
      UUID id,
      UUID eventId,
      String type,
      String title,
      String message,
      Instant createdAt,
      Instant readAt) {}
}
