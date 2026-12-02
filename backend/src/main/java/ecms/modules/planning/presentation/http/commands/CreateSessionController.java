package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.createsession.CreateSessionCommand;
import ecms.modules.planning.application.commands.createsession.CreateSessionHandler;
import ecms.modules.planning.domain.valueobjects.SessionDetails;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateSessionController {
  private final CreateSessionHandler handler;

  public CreateSessionController(CreateSessionHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events/{eid}/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateSessionCommand(
                WebInput.principal(auth),
                eid,
                new SessionDetails(
                    body.title(), body.description(), body.mode(), body.capacity()))));
  }

  public record Body(String title, String description, String mode, int capacity) {}
}
