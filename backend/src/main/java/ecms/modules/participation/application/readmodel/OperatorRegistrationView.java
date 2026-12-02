package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record OperatorRegistrationView(
    UUID id,
    UUID eventId,
    UUID attendeeId,
    String status,
    Instant registeredAt,
    Instant cancelledAt,
    AttendanceView attendance,
    String code,
    String displayName,
    String email) {}
