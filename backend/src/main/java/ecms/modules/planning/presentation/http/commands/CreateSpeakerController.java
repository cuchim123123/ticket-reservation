package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.createspeaker.CreateSpeakerCommand;
import ecms.modules.planning.application.commands.createspeaker.CreateSpeakerHandler;
import ecms.modules.planning.domain.entities.Catalogue.*;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateSpeakerController {
  private final CreateSpeakerHandler handler;

  public CreateSpeakerController(CreateSpeakerHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/speakers")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(Authentication auth, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateSpeakerCommand(
                WebInput.principal(auth),
                new Speaker(
                    UUID.randomUUID(),
                    body.name(),
                    body.bio(),
                    body.contactEmail(),
                    body.active()))));
  }

  public record Body(String name, String bio, String contactEmail, boolean active) {}
}
