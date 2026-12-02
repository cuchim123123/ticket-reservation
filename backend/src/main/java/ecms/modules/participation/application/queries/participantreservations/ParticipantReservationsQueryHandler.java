package ecms.modules.participation.application.queries.participantreservations;

import ecms.modules.participation.application.ports.dao.OperationsDao;
import ecms.modules.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;

public final class ParticipantReservationsQueryHandler {
  private final OperationsDao dao;

  public ParticipantReservationsQueryHandler(OperationsDao dao) {
    this.dao = dao;
  }

  public Page<ReservationDetailView> execute(ParticipantReservationsQuery input) {
    return dao.participantReservations(input.actor(), input.eid(), input.sid(), input.options());
  }
}
