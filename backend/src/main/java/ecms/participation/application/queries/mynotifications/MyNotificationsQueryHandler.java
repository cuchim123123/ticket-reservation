package ecms.participation.application.queries.mynotifications;

import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.NoticeView;
import ecms.shared.Page;

public final class MyNotificationsQueryHandler {
  private final PersonalDao dao;

  public MyNotificationsQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public Page<NoticeView> execute(MyNotificationsQuery input) {
    return dao.myNotifications(input.actor(), input.options());
  }
}
