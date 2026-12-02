package ecms.modules.planning.domain.valueobjects;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.AdmissionMode;
import ecms.shared.Values;

public record SessionDetails(String title, String description, AdmissionMode mode, int capacity) {
  public SessionDetails(String title, String description, String mode, int capacity) {
    this(title, description, AdmissionMode.parse(mode), capacity);
  }

  public SessionDetails {
    title = Values.nonblank(title);
    description = description == null ? "" : description;
    require(mode != null, "INVALID_INPUT", "Select an admission mode.");
    Values.capacity(capacity);
  }
}
