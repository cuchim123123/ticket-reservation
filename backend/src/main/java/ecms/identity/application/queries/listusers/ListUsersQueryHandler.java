package ecms.identity.application.queries.listusers;

import ecms.identity.application.ports.dao.UserDao;
import ecms.identity.application.readmodel.UserView;
import ecms.shared.Page;

public final class ListUsersQueryHandler {
  private final UserDao dao;

  public ListUsersQueryHandler(UserDao dao) {
    this.dao = dao;
  }

  public Page<UserView> execute(ListUsersQuery input) {
    return dao.listUsers(input.actor(), input.options());
  }
}
