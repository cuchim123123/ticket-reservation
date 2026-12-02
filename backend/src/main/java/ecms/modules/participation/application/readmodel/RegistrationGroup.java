package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RegistrationGroup(
    UUID id,
    String title,
    String timezone,
    Instant startsAt,
    String type,
    UUID coverKey,
    List<String> venues,
    List<Registration> registrations,
    List<Reservation> reservations) {
  public record Registration(
      UUID id, String status, Instant registeredAt, Instant cancelledAt, boolean attended) {}

  public record Reservation(
      UUID id,
      UUID registrationId,
      UUID sessionId,
      String title,
      String room,
      String status,
      Instant startsAt,
      Instant endsAt,
      boolean attended) {}
}
