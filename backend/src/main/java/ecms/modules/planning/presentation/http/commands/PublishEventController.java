package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.publishevent.PublishEventCommand;
import ecms.modules.planning.application.commands.publishevent.PublishEventHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PublishEventController {
  private final PublishEventHandler handler;

  public PublishEventController(PublishEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/publish")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID eid) {
    return Map.of("id", handler.execute(new PublishEventCommand(WebInput.principal(auth), eid)));
  }
}
