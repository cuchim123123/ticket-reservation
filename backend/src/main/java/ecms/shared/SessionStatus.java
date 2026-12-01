package ecms.shared;

public enum SessionStatus {
  DRAFT,
  SCHEDULED,
  CANCELLED;

  public static SessionStatus parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid SessionStatus.");
    }
  }
}
