package ecms.modules.identity.infrastructure.persistence.dao;

import ecms.modules.identity.application.ports.dao.UserDao;
import ecms.modules.identity.application.readmodel.UserView;
import ecms.infrastructure.ProjectionMapper;
import ecms.infrastructure.ProjectionSql;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.*;

public final class JdbcIdentityRead implements UserDao {
  private final ProjectionMapper projections;
  private final ProjectionSql sql;

  public JdbcIdentityRead(ProjectionMapper projections, ProjectionSql sql) {
    this.projections = projections;
    this.sql = sql;
  }

  private Map<String, Object> loadMe(Principal p) {
    return sql.scoped(
        p,
        Set.of(),
        () ->
            sql.one(
                "select id,email,display_name,role_code as role,active from users where id=?",
                p.id()));
  }

  private Map<String, Object> loadUser(Principal p, UUID id) {
    return sql.scoped(
        p,
        Set.of("ADMIN"),
        () ->
            sql.one(
                "select id,email,display_name,role_code as role,active from users where id=?", id));
  }

  private Page<Map<String, Object>> loadUsers(Principal p, ReadOptions o) {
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

  public UserView currentUser(Principal actor) {
    return projections.one(loadMe(actor), UserView.class);
  }

  public Page<UserView> listUsers(Principal actor, ReadOptions options) {
    return projections.page(loadUsers(actor, options), UserView.class);
  }

  public UserView getUser(Principal actor, UUID uid) {
    return projections.one(loadUser(actor, uid), UserView.class);
  }
}
