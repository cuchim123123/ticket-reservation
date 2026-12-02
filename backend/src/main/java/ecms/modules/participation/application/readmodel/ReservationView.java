package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record ReservationView(
    UUID id,
    UUID eventId,
    UUID sessionId,
    UUID registrationId,
    String status,
    Instant reservedAt,
    Instant cancelledAt,
    AttendanceView attendance) {}
