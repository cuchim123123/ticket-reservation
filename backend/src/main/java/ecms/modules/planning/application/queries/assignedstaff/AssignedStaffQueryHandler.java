package ecms.modules.planning.application.queries.assignedstaff;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.UserView;
import ecms.shared.Page;

public final class AssignedStaffQueryHandler {
  private final ProgrammeDao dao;

  public AssignedStaffQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<UserView> execute(AssignedStaffQuery input) {
    return dao.assignedStaff(input.actor(), input.eid(), input.options());
  }
}
