package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record WaitlistEntryView(
    UUID eventId,
    UUID sessionId,
    String eventTitle,
    String sessionTitle,
    Instant joinedAt,
    Instant startsAt,
    Instant endsAt,
    String timezone,
    String venue,
    String type,
    UUID coverKey) {}
