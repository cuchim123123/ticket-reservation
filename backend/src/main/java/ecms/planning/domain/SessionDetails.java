package ecms.planning.domain;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.Values;

public record SessionDetails(String title, String description, String mode, int capacity) {
  public SessionDetails {
    title = Values.nonblank(title);
    description = description == null ? "" : description;
    require(
        "OPEN".equals(mode) || "RESERVATION_REQUIRED".equals(mode),
        "INVALID_INPUT",
        "Select an admission mode.");
    Values.capacity(capacity);
  }
}
