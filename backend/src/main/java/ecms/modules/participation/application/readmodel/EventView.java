package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record EventView(
    UUID id,
    String title,
    String description,
    String type,
    String timezone,
    Instant startsAt,
    Instant endsAt,
    Integer capacity,
    Instant registrationOpensAt,
    Instant registrationClosesAt,
    Instant cancellationDeadline,
    UUID organizerId,
    String status,
    Instant publishedAt,
    UUID coverKey) {}
