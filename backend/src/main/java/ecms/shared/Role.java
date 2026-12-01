package ecms.shared;

public enum Role {
  ADMIN,
  ORGANIZER,
  STAFF,
  ATTENDEE;

  public static Role parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid Role.");
    }
  }
}
