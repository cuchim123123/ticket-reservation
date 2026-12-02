package ecms.modules.planning.application.queries.assignedevents;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.shared.EventSummaryView;
import ecms.shared.Page;

public final class AssignedEventsQueryHandler {
  private final ProgrammeDao dao;

  public AssignedEventsQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<EventSummaryView> execute(AssignedEventsQuery input) {
    return dao.assignedEvents(input.actor(), input.options());
  }
}
