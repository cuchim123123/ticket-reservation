package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.cancelsession.CancelSessionCommand;
import ecms.modules.planning.application.commands.cancelsession.CancelSessionHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CancelSessionController {
  private final CancelSessionHandler handler;

  public CancelSessionController(CancelSessionHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/sessions/{sid}/cancel")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid) {
    return Map.of(
        "id",
        handler.execute(new CancelSessionCommand(WebInput.principal(auth), eid, sid)),
        "status",
        "CANCELLED");
  }
}
