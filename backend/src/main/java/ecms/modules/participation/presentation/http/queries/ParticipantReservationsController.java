package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.participantreservations.ParticipantReservationsQuery;
import ecms.modules.participation.application.queries.participantreservations.ParticipantReservationsQueryHandler;
import ecms.modules.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ParticipantReservationsController {
  private final ParticipantReservationsQueryHandler handler;

  public ParticipantReservationsController(ParticipantReservationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/operations/events/{eid}/sessions/{sid}/reservations")
  public Page<ReservationDetailView> execute(
      Authentication auth,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ParticipantReservationsQuery(
            WebInput.principal(auth), eid, sid, WebInput.options(filters, "-reservedAt")));
  }
}
