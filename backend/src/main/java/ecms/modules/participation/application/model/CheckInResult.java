package ecms.modules.participation.application.model;

import java.time.Instant;
import java.util.UUID;

public record CheckInResult(
    String outcome,
    Instant checkedInAt,
    String displayName,
    UUID registrationId,
    UUID reservationId) {}
