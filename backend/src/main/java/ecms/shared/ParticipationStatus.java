package ecms.shared;

public enum ParticipationStatus {
  CONFIRMED,
  CANCELLED;

  public static ParticipationStatus parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid ParticipationStatus.");
    }
  }
}
