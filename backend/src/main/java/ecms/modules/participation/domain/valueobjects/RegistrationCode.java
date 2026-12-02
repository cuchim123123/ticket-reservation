package ecms.modules.participation.domain.valueobjects;

import java.util.Locale;

public final class RegistrationCode {
  private RegistrationCode() {}

  public static String forLookup(String code) {
    if (code == null) return "";
    var trimmed = code.strip();
    var candidate = trimmed.toUpperCase(Locale.ROOT);
    if (!candidate.matches("[A-HJ-KM-NP-Z2-9]{5}[- ]?[A-HJ-KM-NP-Z2-9]{5}")) return trimmed;
    var compact = candidate.replace("-", "").replace(" ", "");
    return compact.substring(0, 5) + "-" + compact.substring(5);
  }
}
