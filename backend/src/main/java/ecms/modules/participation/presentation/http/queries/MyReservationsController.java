package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.myreservations.MyReservationsQuery;
import ecms.modules.participation.application.queries.myreservations.MyReservationsQueryHandler;
import ecms.modules.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyReservationsController {
  private final MyReservationsQueryHandler handler;

  public MyReservationsController(MyReservationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/reservations")
  public Page<ReservationDetailView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new MyReservationsQuery(
            WebInput.principal(auth), WebInput.options(filters, "-reservedAt")));
  }
}
