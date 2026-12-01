package ecms.shared;

public enum EventType {
  CONFERENCE,
  SEMINAR,
  WORKSHOP,
  SYMPOSIUM,
  MEETING;

  public static EventType parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid EventType.");
    }
  }
}
