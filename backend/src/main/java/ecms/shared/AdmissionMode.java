package ecms.shared;

public enum AdmissionMode {
  OPEN,
  RESERVATION_REQUIRED;

  public static AdmissionMode parse(String value) {
    try {
      return valueOf(value);
    } catch (IllegalArgumentException | NullPointerException error) {
      throw new BusinessFailure("INVALID_INPUT", "Invalid AdmissionMode.");
    }
  }
}
