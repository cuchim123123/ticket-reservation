package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RegistrationDetailView(
    UUID id,
    UUID eventId,
    UUID attendeeId,
    String status,
    Instant registeredAt,
    Instant cancelledAt,
    AttendanceView attendance,
    String code,
    EventView event,
    List<ActionView> allowedActions) {
  public RegistrationDetailView {
    allowedActions = List.copyOf(allowedActions);
  }
}
