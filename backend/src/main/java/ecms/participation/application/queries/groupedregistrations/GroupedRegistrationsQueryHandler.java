package ecms.participation.application.queries.groupedregistrations;

import ecms.participation.application.ports.dao.RegistrationGroupsDao;
import ecms.participation.application.readmodel.RegistrationGroup;
import ecms.shared.Page;
import java.time.Clock;

public final class GroupedRegistrationsQueryHandler {
  private final RegistrationGroupsDao dao;
  private final Clock clock;

  public GroupedRegistrationsQueryHandler(RegistrationGroupsDao dao, Clock clock) {
    this.dao = dao;
    this.clock = clock;
  }

  public Page<RegistrationGroup> execute(GroupedRegistrationsQuery input) {
    return dao.groups(input.actor(), input.history(), input.options(), clock.instant());
  }
}
