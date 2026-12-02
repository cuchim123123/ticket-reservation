package ecms.modules.participation.application.queries.myregistration;

import ecms.modules.participation.application.ports.dao.PersonalDao;
import ecms.modules.participation.application.readmodel.RegistrationDetailView;

public final class MyRegistrationQueryHandler {
  private final PersonalDao dao;

  public MyRegistrationQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public RegistrationDetailView execute(MyRegistrationQuery input) {
    return dao.myRegistration(input.actor(), input.rid());
  }
}
