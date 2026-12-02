package ecms.planning.application.queries.publicevent;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.shared.EventSummaryView;

public final class PublicEventQueryHandler {
  private final ProgrammeDao dao;

  public PublicEventQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public EventSummaryView execute(PublicEventQuery input) {
    return dao.publicEvent(input.viewer(), input.eid());
  }
}
