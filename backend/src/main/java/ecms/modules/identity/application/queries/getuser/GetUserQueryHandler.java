package ecms.modules.identity.application.queries.getuser;

import ecms.modules.identity.application.ports.dao.UserDao;
import ecms.modules.identity.application.readmodel.UserView;

public final class GetUserQueryHandler {
  private final UserDao dao;

  public GetUserQueryHandler(UserDao dao) {
    this.dao = dao;
  }

  public UserView execute(GetUserQuery input) {
    return dao.getUser(input.actor(), input.uid());
  }
}
