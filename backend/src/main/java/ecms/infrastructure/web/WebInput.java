package ecms.infrastructure.web;

import com.fasterxml.jackson.databind.*;
import ecms.shared.BusinessFailure;
import ecms.shared.PatchField;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.*;

public final class WebInput {
  private WebInput() {}

  public static Principal principal(org.springframework.security.core.Authentication auth) {
    return auth != null && auth.getPrincipal() instanceof Principal p ? p : null;
  }

  public static ReadOptions options(Map<String, String> params, String defaultSort) {
    var filters = new LinkedHashMap<>(params);
    String page = filters.remove("page"),
        size = filters.remove("pageSize"),
        sort = filters.remove("sort");
    try {
      return new ReadOptions(
          page == null ? 0 : Integer.parseInt(page),
          size == null ? 25 : Integer.parseInt(size),
          sort == null ? defaultSort : sort,
          filters);
    } catch (NumberFormatException e) {
      throw new BusinessFailure("INVALID_REQUEST", "Invalid pagination.");
    }
  }

  public static <T> PatchField<T> field(
      JsonNode body, String key, java.util.function.Function<JsonNode, T> decode) {
    if (!body.has(key)) return PatchField.keep();
    var value = body.get(key);
    return PatchField.set(value.isNull() ? null : decode.apply(value));
  }
}
