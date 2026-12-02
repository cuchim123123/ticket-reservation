package ecms.modules.identity.application;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import java.util.*;

public final class IdentityService implements IdentityAccess {
  private final AccountStore store;

  public IdentityService(AccountStore store) {
    this.store = store;
  }

  public Actor current(Principal p) {
    require(p != null, "UNAUTHENTICATED", "Sign in to continue.");
    var account =
        store
            .find(p.id())
            .orElseThrow(() -> new BusinessFailure("UNAUTHENTICATED", "Sign in to continue."));
    require(
        account.active() && account.sessionVersion() == p.sessionVersion(),
        "UNAUTHENTICATED",
        "Your session has expired.");
    return new Actor(account.id(), account.role(), account.active(), account.sessionVersion());
  }

  public Actor lock(Principal p, List<UUID> subjects) {
    require(p != null, "UNAUTHENTICATED", "Sign in to continue.");
    var ids = new ArrayList<>(subjects);
    ids.add(p.id());
    store.lockUsers(ids);
    return current(p);
  }

  public Actor subject(UUID id) {
    var a = store.find(id).orElseThrow(BusinessFailure::missing);
    return new Actor(a.id(), a.role(), a.active(), a.sessionVersion());
  }
}
