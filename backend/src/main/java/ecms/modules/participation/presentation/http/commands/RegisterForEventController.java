package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.registerforevent.RegisterForEventCommand;
import ecms.modules.participation.application.commands.registerforevent.RegisterForEventHandler;
import ecms.modules.participation.application.model.RegistrationCreated;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RegisterForEventController {
  private final RegisterForEventHandler handler;

  public RegisterForEventController(RegisterForEventHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/events/{eid}/registrations")
  @ResponseStatus(HttpStatus.CREATED)
  public RegistrationCreated execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new RegisterForEventCommand(WebInput.principal(auth), eid));
  }
}
