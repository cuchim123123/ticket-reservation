package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.cancelevent.CancelEventCommand;
import ecms.modules.planning.application.commands.cancelevent.CancelEventHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CancelEventController {
  private final CancelEventHandler handler;

  public CancelEventController(CancelEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/cancel")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID eid) {
    return Map.of(
        "id",
        handler.execute(new CancelEventCommand(WebInput.principal(auth), eid)),
        "status",
        "CANCELLED");
  }
}
