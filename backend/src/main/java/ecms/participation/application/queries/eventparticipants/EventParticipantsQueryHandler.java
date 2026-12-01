package ecms.participation.application.queries.eventparticipants;

import ecms.participation.application.ports.dao.OperationsDao;
import ecms.participation.application.readmodel.ParticipantsView;

public final class EventParticipantsQueryHandler {
  private final OperationsDao dao;

  public EventParticipantsQueryHandler(OperationsDao dao) {
    this.dao = dao;
  }

  public ParticipantsView execute(EventParticipantsQuery input) {
    return dao.eventParticipants(input.actor(), input.eid());
  }
}
