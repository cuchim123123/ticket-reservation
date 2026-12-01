package ecms.planning.application.queries.assignedevents;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.EventSummaryView;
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
