package ecms.shared;

import static ecms.shared.BusinessFailure.require;

import java.util.Map;

public record ReadOptions(int page, int pageSize, String sort, Map<String, String> filters) {
  public ReadOptions {
    require(page >= 0 && pageSize > 0 && pageSize <= 100, "INVALID_REQUEST", "Invalid pagination.");
    filters = Map.copyOf(filters);
  }
}
