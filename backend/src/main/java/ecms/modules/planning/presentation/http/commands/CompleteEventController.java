package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.completeevent.CompleteEventCommand;
import ecms.modules.planning.application.commands.completeevent.CompleteEventHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CompleteEventController {
  private final CompleteEventHandler handler;

  public CompleteEventController(CompleteEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/complete")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID eid) {
    return Map.of("id", handler.execute(new CompleteEventCommand(WebInput.principal(auth), eid)));
  }
}
