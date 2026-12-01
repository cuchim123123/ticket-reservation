package ecms.identity.adapter.jdbc;

import ecms.identity.application.IdentityRead;
import ecms.infrastructure.ProjectionSql;
import ecms.shared.*;
import java.util.*;

public final class JdbcIdentityRead implements IdentityRead {
  private final ProjectionSql sql;

  public JdbcIdentityRead(ProjectionSql sql) {
    this.sql = sql;
  }

  public Map<String, Object> me(Principal p) {
    return sql.scoped(
        p,
        Set.of(),
        () ->
            sql.one(
                "select id,email,display_name,role_code as role,active from users where id=?",
                p.id()));
  }

  public Map<String, Object> user(Principal p, UUID id) {
    return sql.scoped(
        p,
        Set.of("ADMIN"),
        () ->
            sql.one(
                "select id,email,display_name,role_code as role,active from users where id=?", id));
  }

  public Page<Map<String, Object>> users(Principal p, ReadOptions o) {
    return sql.scoped(
        p,
        Set.of("ADMIN"),
        () ->
            sql.page(
                "select id,email,display_name,role_code as role,active from users",
                List.of(),
                o,
                Map.of("displayName", "display_name", "email", "email"),
                Map.of("active", "active", "role", "role"),
                List.of("display_name", "email")));
  }
}
