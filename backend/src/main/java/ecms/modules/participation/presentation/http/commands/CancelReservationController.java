package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.cancelreservation.CancelReservationCommand;
import ecms.modules.participation.application.commands.cancelreservation.CancelReservationHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CancelReservationController {
  private final CancelReservationHandler handler;

  public CancelReservationController(CancelReservationHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/me/reservations/{rid}/cancel")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID rid) {
    return Map.of(
        "id",
        handler.execute(new CancelReservationCommand(WebInput.principal(auth), rid)),
        "status",
        "CANCELLED");
  }
}
