package ecms.modules.identity.infrastructure.persistence.repositories;

import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.domain.entities.Account;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public final class JdbcAccountStore implements AccountStore {
  private final JdbcTemplate jdbc;

  public JdbcAccountStore(JdbcTemplate j) {
    jdbc = j;
  }

  private final RowMapper<Account> mapper =
      (r, n) ->
          new Account(
              r.getObject("id", UUID.class),
              r.getString("email"),
              r.getString("display_name"),
              r.getString("role_code"),
              r.getBoolean("active"),
              r.getString("password_hash"),
              r.getLong("session_version"));

  public void lockAdminGuard() {
    jdbc.queryForList("select code from roles where code='ADMIN' for no key update");
  }

  public void lockUsers(List<UUID> ids) {
    ids.stream()
        .distinct()
        .sorted(Comparator.comparing(UUID::toString))
        .forEach(
            id -> {
              if (jdbc.queryForList("select id from users where id=? for no key update", id)
                  .isEmpty()) throw ecms.shared.BusinessFailure.missing();
            });
  }

  public Optional<Account> find(UUID id) {
    return jdbc.query("select * from users where id=?", mapper, id).stream().findFirst();
  }

  public Optional<Account> byEmail(String email) {
    return jdbc.query("select * from users where email=?", mapper, email).stream().findFirst();
  }

  public int activeAdmins() {
    return jdbc.queryForObject(
        "select count(*) from users where active and role_code='ADMIN'", Integer.class);
  }

  public void save(Account a) {
    jdbc.update(
        """
insert into users(id,email,display_name,role_code,active,password_hash,session_version) values (?,?,?,?,?,?,?)
on conflict(id) do update set email=excluded.email,display_name=excluded.display_name,role_code=excluded.role_code,
active=excluded.active,password_hash=excluded.password_hash,session_version=excluded.session_version
""",
        a.id(),
        a.email(),
        a.displayName(),
        a.role().name(),
        a.active(),
        a.passwordHash(),
        a.sessionVersion());
  }
}
