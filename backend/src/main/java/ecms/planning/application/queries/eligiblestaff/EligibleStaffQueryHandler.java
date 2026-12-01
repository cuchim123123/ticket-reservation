package ecms.planning.application.queries.eligiblestaff;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.UserView;
import ecms.shared.Page;

public final class EligibleStaffQueryHandler {
  private final ProgrammeDao dao;

  public EligibleStaffQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<UserView> execute(EligibleStaffQuery input) {
    return dao.eligibleStaff(input.actor(), input.eid(), input.options());
  }
}
