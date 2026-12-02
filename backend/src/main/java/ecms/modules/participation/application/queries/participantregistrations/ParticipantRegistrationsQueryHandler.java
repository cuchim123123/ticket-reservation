package ecms.modules.participation.application.queries.participantregistrations;

import ecms.modules.participation.application.ports.dao.OperationsDao;
import ecms.modules.participation.application.readmodel.OperatorRegistrationView;
import ecms.shared.Page;

public final class ParticipantRegistrationsQueryHandler {
  private final OperationsDao dao;

  public ParticipantRegistrationsQueryHandler(OperationsDao dao) {
    this.dao = dao;
  }

  public Page<OperatorRegistrationView> execute(ParticipantRegistrationsQuery input) {
    return dao.participantRegistrations(input.actor(), input.eid(), input.options());
  }
}
