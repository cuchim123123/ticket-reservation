package ecms.participation.application.queries.myregistration;

import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.RegistrationDetailView;

public final class MyRegistrationQueryHandler {
  private final PersonalDao dao;

  public MyRegistrationQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public RegistrationDetailView execute(MyRegistrationQuery input) {
    return dao.myRegistration(input.actor(), input.rid());
  }
}
