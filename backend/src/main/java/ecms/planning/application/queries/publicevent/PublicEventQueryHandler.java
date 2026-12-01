package ecms.planning.application.queries.publicevent;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.EventSummaryView;

public final class PublicEventQueryHandler {
  private final ProgrammeDao dao;

  public PublicEventQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public EventSummaryView execute(PublicEventQuery input) {
    return dao.publicEvent(input.eid());
  }
}
