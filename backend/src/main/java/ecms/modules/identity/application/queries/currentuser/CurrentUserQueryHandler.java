package ecms.modules.identity.application.queries.currentuser;

import ecms.modules.identity.application.ports.dao.UserDao;
import ecms.modules.identity.application.readmodel.UserView;

public final class CurrentUserQueryHandler {
  private final UserDao dao;

  public CurrentUserQueryHandler(UserDao dao) {
    this.dao = dao;
  }

  public UserView execute(CurrentUserQuery input) {
    return dao.currentUser(input.actor());
  }
}
