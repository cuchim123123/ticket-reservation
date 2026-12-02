package ecms.modules.participation.application.queries.myparticipation;

import ecms.modules.participation.application.ports.dao.PersonalDao;
import ecms.modules.participation.application.readmodel.MyDataView;

public final class MyParticipationQueryHandler {
  private final PersonalDao dao;

  public MyParticipationQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public MyDataView execute(MyParticipationQuery input) {
    return dao.myParticipation(input.actor());
  }
}
