package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.createroom.CreateRoomCommand;
import ecms.modules.planning.application.commands.createroom.CreateRoomHandler;
import ecms.modules.planning.domain.entities.Catalogue.*;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateRoomController {
  private final CreateRoomHandler handler;

  public CreateRoomController(CreateRoomHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/rooms")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(Authentication auth, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateRoomCommand(
                WebInput.principal(auth),
                new Room(
                    UUID.randomUUID(),
                    body.venueId(),
                    body.name(),
                    body.capacity(),
                    body.active()))));
  }

  public record Body(UUID venueId, String name, int capacity, boolean active) {}
}
