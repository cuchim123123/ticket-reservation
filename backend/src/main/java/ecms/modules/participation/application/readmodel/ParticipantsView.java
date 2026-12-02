package ecms.modules.participation.application.readmodel;

import java.util.List;

public record ParticipantsView(
    List<OperatorRegistrationView> registrations,
    List<ReservationView> reservations,
    List<SessionView> sessions) {
  public ParticipantsView {
    registrations = List.copyOf(registrations);
    reservations = List.copyOf(reservations);
    sessions = List.copyOf(sessions);
  }
}
