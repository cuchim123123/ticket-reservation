package ecms.planning.application.queries.ownedevents;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.EventSummaryView;
import ecms.shared.Page;

public final class OwnedEventsQueryHandler {
  private final ProgrammeDao dao;

  public OwnedEventsQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<EventSummaryView> execute(OwnedEventsQuery input) {
    return dao.ownedEvents(input.actor(), input.options());
  }
}
