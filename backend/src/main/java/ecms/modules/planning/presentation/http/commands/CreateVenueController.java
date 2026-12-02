package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.createvenue.CreateVenueCommand;
import ecms.modules.planning.application.commands.createvenue.CreateVenueHandler;
import ecms.modules.planning.domain.entities.Catalogue.*;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateVenueController {
  private final CreateVenueHandler handler;

  public CreateVenueController(CreateVenueHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/venues")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(Authentication auth, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateVenueCommand(
                WebInput.principal(auth),
                new Venue(UUID.randomUUID(), body.name(), body.address(), body.active()))));
  }

  public record Body(String name, String address, boolean active) {}
}
