package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.checkinevent.CheckInEventCommand;
import ecms.modules.participation.application.commands.checkinevent.CheckInEventHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CheckInEventController {
  private final CheckInEventHandler handler;

  public CheckInEventController(CheckInEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/operations/events/{eid}/check-ins")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @RequestBody Body body) {
    var r = handler.execute(new CheckInEventCommand(WebInput.principal(auth), eid, body.code()));
    return Map.of(
        "outcome",
        r.outcome(),
        "checkedInAt",
        r.checkedInAt(),
        "displayName",
        r.displayName(),
        "registrationId",
        r.registrationId());
  }

  public record Body(String code) {}
}
