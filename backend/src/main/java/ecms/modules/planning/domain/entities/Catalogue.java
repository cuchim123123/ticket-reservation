package ecms.modules.planning.domain.entities;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.Values;
import java.util.UUID;

public final class Catalogue {
  private Catalogue() {}

  public record Venue(UUID id, String name, String address, boolean active) {
    public Venue {
      name = Values.nonblank(name);
      address = address == null ? "" : address;
    }

    public void validate(boolean activeRooms) {
      require(
          active || !activeRooms,
          "ACTIVE_REFERENCES",
          "Deactivate the venue’s active rooms first.");
    }
  }

  public record Room(UUID id, UUID venueId, String name, int capacity, boolean active) {
    public Room {
      name = Values.nonblank(name);
      Values.capacity(capacity);
      require(venueId != null, "INVALID_INPUT", "Choose a venue.");
    }

    public void validate(UUID previousVenue, boolean venueActive, boolean incompatible) {
      require(
          previousVenue == null || previousVenue.equals(venueId),
          "INVALID_INPUT",
          "An existing room’s venue is fixed.");
      require(
          !active || venueActive, "NOT_ELIGIBLE", "Activate the venue before activating its room.");
      require(
          !incompatible,
          "ACTIVE_REFERENCES",
          "This change would invalidate a running or future allocation.");
    }
  }

  public record Speaker(UUID id, String name, String bio, String contactEmail, boolean active) {
    public Speaker {
      name = Values.nonblank(name);
      bio = bio == null ? "" : bio;
      contactEmail = contactEmail == null || contactEmail.isBlank() ? null : contactEmail.trim();
      require(
          contactEmail == null || contactEmail.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"),
          "INVALID_INPUT",
          "Enter a valid contact email.");
    }

    public void validate(boolean allocated) {
      require(
          active || !allocated,
          "ACTIVE_REFERENCES",
          "This speaker has a running or future assignment.");
    }
  }
}
