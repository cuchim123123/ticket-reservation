package ecms.participation.application.queries.myreservations;

import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;

public final class MyReservationsQueryHandler {
  private final PersonalDao dao;

  public MyReservationsQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public Page<ReservationDetailView> execute(MyReservationsQuery input) {
    return dao.myReservations(input.actor(), input.options());
  }
}
