package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.updatevenue.UpdateVenueCommand;
import ecms.modules.planning.application.commands.updatevenue.UpdateVenueHandler;
import ecms.modules.planning.application.model.VenuePatch;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateVenueController {
  private final UpdateVenueHandler handler;

  public UpdateVenueController(UpdateVenueHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/venues/{id}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID id,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateVenueCommand(
                WebInput.principal(auth),
                id,
                new VenuePatch(
                    WebInput.field(body, "name", v -> v.asText()),
                    WebInput.field(body, "address", v -> v.asText()),
                    WebInput.field(body, "active", v -> v.booleanValue())))));
  }
}
