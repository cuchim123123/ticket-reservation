package ecms.shared;

import static ecms.shared.BusinessFailure.require;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Values {
  private Values() {}

  public static String nonblank(String s) {
    require(s != null && !s.isBlank(), "INVALID_INPUT", "A required text field is empty.");
    return s.trim();
  }

  public static int capacity(int n) {
    require(n > 0, "INVALID_INPUT", "Capacity must be positive.");
    return n;
  }

  public static void window(Instant now, Instant open, Instant close, String code) {
    require(
        open != null && close != null && !now.isBefore(open) && now.isBefore(close),
        code,
        "This action is outside its opening window.");
  }

  public static List<UUID> unique(List<UUID> ids) {
    require(
        ids != null
            && ids.stream().noneMatch(java.util.Objects::isNull)
            && ids.size() == ids.stream().distinct().count(),
        "INVALID_INPUT",
        "Choose distinct valid identifiers.");
    return List.copyOf(ids);
  }
}
