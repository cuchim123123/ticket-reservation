package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.updateevent.UpdateEventCommand;
import ecms.modules.planning.application.commands.updateevent.UpdateEventHandler;
import ecms.modules.planning.application.model.EventDetailsPatch;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateEventController {
  private final UpdateEventHandler handler;

  public UpdateEventController(UpdateEventHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/organizer/events/{eid}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID eid,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateEventCommand(
                WebInput.principal(auth),
                eid,
                new EventDetailsPatch(
                    WebInput.field(body, "title", v -> v.asText()),
                    WebInput.field(body, "description", v -> v.asText()),
                    WebInput.field(body, "type", v -> v.asText()),
                    WebInput.field(body, "timezone", v -> v.asText()),
                    WebInput.field(body, "startsAt", v -> Instant.parse(v.asText())),
                    WebInput.field(body, "endsAt", v -> Instant.parse(v.asText())),
                    WebInput.field(body, "capacity", v -> v.intValue()),
                    WebInput.field(body, "registrationOpensAt", v -> Instant.parse(v.asText())),
                    WebInput.field(body, "registrationClosesAt", v -> Instant.parse(v.asText())),
                    WebInput.field(
                        body, "cancellationDeadline", v -> Instant.parse(v.asText()))))));
  }
}
