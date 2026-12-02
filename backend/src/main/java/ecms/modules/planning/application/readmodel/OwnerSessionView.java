package ecms.modules.planning.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OwnerSessionView(
    UUID id,
    UUID eventId,
    String title,
    String description,
    String mode,
    Integer capacity,
    String status,
    Instant publicAt,
    UUID roomId,
    Instant startsAt,
    Instant endsAt,
    Instant reservationOpensAt,
    Instant reservationClosesAt,
    List<UUID> speakerIds,
    Integer confirmed,
    List<ActionView> allowedActions,
    List<String> editableFields) {
  public OwnerSessionView {
    speakerIds = List.copyOf(speakerIds);
    allowedActions = List.copyOf(allowedActions);
    editableFields = List.copyOf(editableFields);
  }
}
