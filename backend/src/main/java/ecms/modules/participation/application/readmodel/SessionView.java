package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessionView(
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
    List<UUID> speakerIds) {
  public SessionView {
    speakerIds = List.copyOf(speakerIds);
  }
}
