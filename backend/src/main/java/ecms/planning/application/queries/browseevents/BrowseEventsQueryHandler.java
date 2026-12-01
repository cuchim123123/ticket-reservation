package ecms.planning.application.queries.browseevents;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.EventSummaryView;
import ecms.shared.Page;

public final class BrowseEventsQueryHandler {
  private final ProgrammeDao dao;

  public BrowseEventsQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<EventSummaryView> execute(BrowseEventsQuery input) {
    return dao.browseEvents(input.options());
  }
}
