package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.startevent.StartEventCommand;
import ecms.modules.planning.application.commands.startevent.StartEventHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class StartEventController {
  private final StartEventHandler handler;

  public StartEventController(StartEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/start")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID eid) {
    return Map.of("id", handler.execute(new StartEventCommand(WebInput.principal(auth), eid)));
  }
}
