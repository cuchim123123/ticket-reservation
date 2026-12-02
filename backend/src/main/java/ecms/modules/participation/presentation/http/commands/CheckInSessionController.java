package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.checkinsession.CheckInSessionCommand;
import ecms.modules.participation.application.commands.checkinsession.CheckInSessionHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CheckInSessionController {
  private final CheckInSessionHandler handler;

  public CheckInSessionController(CheckInSessionHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/operations/events/{eid}/sessions/{sid}/check-ins")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid, @RequestBody Body body) {
    var r =
        handler.execute(new CheckInSessionCommand(WebInput.principal(auth), eid, sid, body.code()));
    return Map.of(
        "outcome",
        r.outcome(),
        "checkedInAt",
        r.checkedInAt(),
        "displayName",
        r.displayName(),
        "registrationId",
        r.registrationId(),
        "reservationId",
        r.reservationId());
  }

  public record Body(String code) {}
}
