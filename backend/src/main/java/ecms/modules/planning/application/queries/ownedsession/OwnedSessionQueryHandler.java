package ecms.modules.planning.application.queries.ownedsession;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.OwnerSessionView;

public final class OwnedSessionQueryHandler {
  private final ProgrammeDao dao;

  public OwnedSessionQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public OwnerSessionView execute(OwnedSessionQuery input) {
    return dao.ownedSession(input.actor(), input.eid(), input.sid());
  }
}
