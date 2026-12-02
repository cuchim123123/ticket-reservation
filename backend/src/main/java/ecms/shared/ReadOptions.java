package ecms.shared;

import static ecms.shared.BusinessFailure.require;

import java.util.Map;

public record ReadOptions(int page, int pageSize, String sort, Map<String, String> filters) {
  public static final int MAX_PAGE_SIZE = 100;

  public ReadOptions {
    require(
        page >= 0 && pageSize > 0 && pageSize <= MAX_PAGE_SIZE,
        "INVALID_REQUEST",
        "Invalid pagination.");
    filters = Map.copyOf(filters);
  }
}
