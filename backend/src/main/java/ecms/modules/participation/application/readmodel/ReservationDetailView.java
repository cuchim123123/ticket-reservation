package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReservationDetailView(
    UUID id,
    UUID eventId,
    UUID sessionId,
    UUID registrationId,
    String status,
    Instant reservedAt,
    Instant cancelledAt,
    AttendanceView attendance,
    String sessionTitle,
    List<ActionView> allowedActions) {
  public ReservationDetailView {
    allowedActions = List.copyOf(allowedActions);
  }
}
