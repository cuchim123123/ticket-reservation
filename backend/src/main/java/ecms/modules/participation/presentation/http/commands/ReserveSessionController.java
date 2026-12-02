package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.reservesession.ReserveSessionCommand;
import ecms.modules.participation.application.commands.reservesession.ReserveSessionHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReserveSessionController {
  private final ReserveSessionHandler handler;

  public ReserveSessionController(ReserveSessionHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/events/{eid}/sessions/{sid}/reservations")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid) {
    return Map.of(
        "id", handler.execute(new ReserveSessionCommand(WebInput.principal(auth), eid, sid)));
  }
}
