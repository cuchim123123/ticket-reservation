package ecms.participation.application.queries.myregistrations;

import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.RegistrationDetailView;
import ecms.shared.Page;

public final class MyRegistrationsQueryHandler {
  private final PersonalDao dao;

  public MyRegistrationsQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public Page<RegistrationDetailView> execute(MyRegistrationsQuery input) {
    return dao.myRegistrations(input.actor(), input.options());
  }
}
