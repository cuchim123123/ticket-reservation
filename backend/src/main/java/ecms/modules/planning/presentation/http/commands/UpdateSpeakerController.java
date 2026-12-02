package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.updatespeaker.UpdateSpeakerCommand;
import ecms.modules.planning.application.commands.updatespeaker.UpdateSpeakerHandler;
import ecms.modules.planning.application.model.SpeakerPatch;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateSpeakerController {
  private final UpdateSpeakerHandler handler;

  public UpdateSpeakerController(UpdateSpeakerHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/speakers/{id}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID id,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateSpeakerCommand(
                WebInput.principal(auth),
                id,
                new SpeakerPatch(
                    WebInput.field(body, "name", v -> v.asText()),
                    WebInput.field(body, "bio", v -> v.asText()),
                    WebInput.field(body, "contactEmail", v -> v.asText()),
                    WebInput.field(body, "active", v -> v.booleanValue())))));
  }
}
