package ecms.planning.application.queries.ownedsessions;

import ecms.planning.application.ports.dao.ProgrammeDao;
import ecms.planning.application.readmodel.OwnerSessionView;
import ecms.shared.Page;

public final class OwnedSessionsQueryHandler {
  private final ProgrammeDao dao;

  public OwnedSessionsQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public Page<OwnerSessionView> execute(OwnedSessionsQuery input) {
    return dao.ownedSessions(input.actor(), input.eid(), input.options());
  }
}
