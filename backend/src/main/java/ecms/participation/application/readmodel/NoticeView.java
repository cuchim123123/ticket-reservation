package ecms.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record NoticeView(
    UUID id,
    UUID userId,
    UUID eventId,
    UUID sessionId,
    String type,
    String title,
    String message,
    Instant createdAt,
    Instant readAt) {}
