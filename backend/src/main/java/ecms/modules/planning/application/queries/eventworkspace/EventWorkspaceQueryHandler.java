package ecms.modules.planning.application.queries.eventworkspace;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.WorkspaceView;

public final class EventWorkspaceQueryHandler {
  private final ProgrammeDao dao;

  public EventWorkspaceQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public WorkspaceView execute(EventWorkspaceQuery input) {
    return dao.eventWorkspace(input.actor(), input.eid());
  }
}
