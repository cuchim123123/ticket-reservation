package ecms.modules.identity.application.ports.repositories;

import ecms.modules.identity.domain.entities.Account;
import java.util.*;

public interface AccountStore {
  void lockAdminGuard();

  Optional<Account> find(UUID id);

  Optional<Account> byEmail(String email);

  void lockUsers(List<UUID> ids);

  int activeAdmins();

  void save(Account account);
}
