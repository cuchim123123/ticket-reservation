package ecms.modules.planning.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record CalendarEntry(
    UUID eventId,
    UUID sessionId,
    String eventTitle,
    String title,
    String status,
    Instant startsAt,
    Instant endsAt,
    String timezone,
    String venue,
    String room) {}
