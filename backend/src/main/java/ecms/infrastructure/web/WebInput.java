package ecms.infrastructure.web;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import ecms.shared.*;
import java.time.Instant;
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

  public static <T> T merge(
      ObjectMapper mapper,
      Map<String, Object> patch,
      T current,
      Class<T> type,
      Set<String> allowed) {
    BusinessFailure.require(
        !patch.isEmpty() && allowed.containsAll(patch.keySet()),
        "INVALID_REQUEST",
        "Only writable properties may be submitted.");
    ObjectNode base = mapper.valueToTree(current);
    patch.forEach((k, v) -> base.set(k, mapper.valueToTree(v)));
    try {
      return mapper.treeToValue(base, type);
    } catch (Exception e) {
      Throwable cause = e;
      while (cause.getCause() != null) cause = cause.getCause();
      if (cause instanceof BusinessFailure failure) throw failure;
      throw new BusinessFailure("INVALID_REQUEST", "Invalid request fields.");
    }
  }

  public static void instants(Object value) {
    if (value instanceof Map<?, ?> m) m.forEach((k, v) -> instants(v));
    else if (value instanceof Iterable<?> i) i.forEach(WebInput::instants);
    else if (value instanceof Instant i)
      BusinessFailure.require(
          i.getNano() % 1_000_000 == 0, "INVALID_INPUT", "Use millisecond date precision.");
  }
}
