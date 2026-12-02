package ecms.modules.identity.domain.entities;

import static ecms.shared.BusinessFailure.require;

import ecms.shared.Role;
import ecms.shared.Values;
import java.util.*;

public record Account(
    UUID id,
    String email,
    String displayName,
    Role role,
    boolean active,
    String passwordHash,
    long sessionVersion) {
  public Account(
      UUID id,
      String email,
      String displayName,
      String role,
      boolean active,
      String passwordHash,
      long sessionVersion) {
    this(id, email, displayName, Role.parse(role), active, passwordHash, sessionVersion);
  }

  public Account {
    email = Values.nonblank(email).toLowerCase(Locale.ROOT);
    require(email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"), "INVALID_INPUT", "Enter a valid email.");
    displayName = Values.nonblank(displayName);
    require(role != null, "INVALID_INPUT", "Select a valid role.");
    require(
        id != null && passwordHash != null && !passwordHash.isBlank() && sessionVersion >= 0,
        "INVALID_INPUT",
        "Invalid account state.");
  }

  public Account updateProfile(String name, String email) {
    var normalized = Values.nonblank(email).toLowerCase(Locale.ROOT);
    return new Account(
        id,
        normalized,
        name,
        role,
        active,
        passwordHash,
        sessionVersion + (this.email.equals(normalized) ? 0 : 1));
  }

  public Account revise(
      String email, String name, String role, boolean active, int admins, boolean references) {
    boolean losing = this.active && (!active || this.role != Role.parse(role));
    if (losing) {
      require(
          this.role != Role.ADMIN || admins > 1,
          "LAST_ADMIN",
          "Keep at least one active administrator.");
      require(
          !references,
          "ACTIVE_REFERENCES",
          "Resolve active event ownership, staff assignments or participation first.");
    }
    return new Account(
        id,
        email,
        name,
        role,
        active,
        passwordHash,
        sessionVersion + (this.active && !active ? 1 : 0));
  }
}
