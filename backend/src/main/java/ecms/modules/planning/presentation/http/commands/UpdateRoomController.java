package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.updateroom.UpdateRoomCommand;
import ecms.modules.planning.application.commands.updateroom.UpdateRoomHandler;
import ecms.modules.planning.application.model.RoomPatch;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateRoomController {
  private final UpdateRoomHandler handler;

  public UpdateRoomController(UpdateRoomHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/rooms/{id}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID id,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateRoomCommand(
                WebInput.principal(auth),
                id,
                new RoomPatch(
                    WebInput.field(body, "venueId", v -> UUID.fromString(v.asText())),
                    WebInput.field(body, "name", v -> v.asText()),
                    WebInput.field(body, "capacity", v -> v.intValue()),
                    WebInput.field(body, "active", v -> v.booleanValue())))));
  }
}
