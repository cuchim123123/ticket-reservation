package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.createevent.CreateEventCommand;
import ecms.modules.planning.application.commands.createevent.CreateEventHandler;
import ecms.modules.planning.domain.valueobjects.EventDetails;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateEventController {
  private final CreateEventHandler handler;

  public CreateEventController(CreateEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/organizer/events")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(Authentication auth, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateEventCommand(
                WebInput.principal(auth),
                new EventDetails(
                    body.title(),
                    body.description(),
                    body.type(),
                    body.timezone(),
                    body.startsAt(),
                    body.endsAt(),
                    body.capacity(),
                    body.registrationOpensAt(),
                    body.registrationClosesAt(),
                    body.cancellationDeadline()))));
  }

  public record Body(
      String title,
      String description,
      String type,
      String timezone,
      Instant startsAt,
      Instant endsAt,
      int capacity,
      Instant registrationOpensAt,
      Instant registrationClosesAt,
      Instant cancellationDeadline) {}
}
