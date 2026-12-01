package ecms.shared;

import java.util.Map;

public final class BusinessFailure extends RuntimeException {
  private final String code;
  private final Map<String, java.util.List<String>> fields;

  public BusinessFailure(String code, String message) {
    this(code, message, Map.of());
  }

  public BusinessFailure(String code, String message, Map<String, java.util.List<String>> fields) {
    super(message);
    this.code = code;
    this.fields = fields;
  }

  public String code() {
    return code;
  }

  public Map<String, java.util.List<String>> fields() {
    return fields;
  }

  public static void require(boolean condition, String code, String message) {
    if (!condition) throw new BusinessFailure(code, message);
  }

  public static BusinessFailure missing() {
    return new BusinessFailure("NOT_FOUND", "This resource is unavailable.");
  }
}
