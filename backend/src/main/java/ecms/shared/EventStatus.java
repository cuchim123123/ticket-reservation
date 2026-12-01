package ecms.shared;

public enum EventStatus {
  DRAFT,
  PUBLISHED,
  ONGOING,
  COMPLETED,
  CANCELLED;

  public static EventStatus parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid EventStatus.");
    }
  }
}
