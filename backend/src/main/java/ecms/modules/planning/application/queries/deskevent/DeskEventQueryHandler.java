package ecms.modules.planning.application.queries.deskevent;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.EventDataView;

public final class DeskEventQueryHandler {
  private final ProgrammeDao dao;

  public DeskEventQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public EventDataView execute(DeskEventQuery input) {
    return dao.deskEvent(input.actor(), input.eid());
  }
}
