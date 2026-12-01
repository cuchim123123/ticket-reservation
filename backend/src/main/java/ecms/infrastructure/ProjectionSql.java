package ecms.infrastructure;

import ecms.shared.BusinessFailure;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import ecms.shared.TransactionRunner;
import java.sql.Timestamp;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;

public final class ProjectionSql {
  private final JdbcTemplate jdbc;
  private final TransactionRunner tx;

  public ProjectionSql(JdbcTemplate j, TransactionRunner tx) {
    jdbc = j;
    this.tx = tx;
  }

  public List<Map<String, Object>> rows(String sql, Object... args) {
    return jdbc.queryForList(sql, args).stream()
        .map(
            row -> {
              Map<String, Object> dto = new LinkedHashMap<>();
              row.forEach(
                  (key, value) -> {
                    StringBuilder name = new StringBuilder();
                    boolean upper = false;
                    for (char c : key.toCharArray()) {
                      if (c == '_') upper = true;
                      else {
                        name.append(upper ? Character.toUpperCase(c) : c);
                        upper = false;
                      }
                    }
                    if (value instanceof java.sql.Array array) {
                      try {
                        value = Arrays.asList((Object[]) array.getArray());
                      } catch (java.sql.SQLException ex) {
                        throw new IllegalStateException(ex);
                      }
                    }
                    dto.put(name.toString(), value instanceof Timestamp t ? t.toInstant() : value);
                  });
              return dto;
            })
        .toList();
  }

  public Map<String, Object> one(String sql, Object... args) {
    return rows(sql, args).stream().findFirst().orElseThrow(BusinessFailure::missing);
  }

  public <T> T scoped(Principal p, Set<String> roles, Supplier<T> work) {
    return tx.read(
        () -> {
          role(p, roles);
          return work.get();
        });
  }

  public String role(Principal p, Set<String> roles) {
    BusinessFailure.require(p != null, "UNAUTHENTICATED", "Sign in to continue.");
    var found =
        jdbc.queryForList(
            "select role_code from users where id=? and active and session_version=?",
            p.id(),
            p.sessionVersion());
    BusinessFailure.require(!found.isEmpty(), "UNAUTHENTICATED", "Your session has expired.");
    String role = (String) found.getFirst().get("role_code");
    BusinessFailure.require(
        roles.isEmpty() || roles.contains(role),
        "FORBIDDEN",
        "Your current role cannot access this operation.");
    return role;
  }

  public Page<Map<String, Object>> page(
      String sql,
      List<Object> args,
      ReadOptions o,
      Map<String, String> sorts,
      Map<String, String> filters,
      List<String> searchable) {
    StringBuilder where = new StringBuilder("select * from (" + sql + ") projection where true");
    var bound = new ArrayList<>(args);
    for (var f : o.filters().entrySet()) {
      if (f.getKey().equals("q")) {
        if (!f.getValue().isBlank() && !searchable.isEmpty()) {
          where
              .append(" and (")
              .append(
                  String.join(
                      " or ", searchable.stream().map(c -> c + " ilike ? escape '!'").toList()))
              .append(")");
          String pattern =
              "%" + f.getValue().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
          searchable.forEach(c -> bound.add(pattern));
        }
      } else {
        String expr = filters.get(f.getKey());
        BusinessFailure.require(expr != null, "INVALID_REQUEST", "Unsupported filter.");
        where.append(" and ").append(expr).append("=?");
        Object value = f.getValue();
        if (Set.of("active", "attended", "unread").contains(f.getKey())) {
          BusinessFailure.require(
              Set.of("true", "false").contains(f.getValue()),
              "INVALID_REQUEST",
              "Use a boolean filter.");
          value = Boolean.valueOf(f.getValue());
        } else if (f.getKey().endsWith("Id")) value = UUID.fromString(f.getValue());
        else if (f.getKey().equals("status"))
          BusinessFailure.require(
              Set.of(
                      "DRAFT",
                      "SCHEDULED",
                      "PUBLISHED",
                      "ONGOING",
                      "COMPLETED",
                      "CANCELLED",
                      "CONFIRMED")
                  .contains(f.getValue()),
              "INVALID_REQUEST",
              "Invalid status.");
        bound.add(value);
      }
    }
    String sort = o.sort() == null ? sorts.keySet().iterator().next() : o.sort();
    String expr = sorts.get(sort);
    BusinessFailure.require(expr != null, "INVALID_REQUEST", "Unsupported sort.");
    long total =
        jdbc.queryForObject(
            "select count(*) from (" + where + ") counted", Long.class, bound.toArray());
    where.append(" order by ").append(expr).append(" nulls last, id asc limit ? offset ?");
    bound.add(o.pageSize());
    bound.add((long) o.page() * o.pageSize());
    return new Page<>(rows(where.toString(), bound.toArray()), o.page(), o.pageSize(), total);
  }

  public JdbcTemplate jdbc() {
    return jdbc;
  }
}
