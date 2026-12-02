package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.cancelregistration.CancelRegistrationCommand;
import ecms.modules.participation.application.commands.cancelregistration.CancelRegistrationHandler;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CancelRegistrationController {
  private final CancelRegistrationHandler handler;

  public CancelRegistrationController(CancelRegistrationHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/me/registrations/{rid}/cancel")
  public Map<String, Object> execute(Authentication auth, @PathVariable UUID rid) {
    return Map.of(
        "id",
        handler.execute(new CancelRegistrationCommand(WebInput.principal(auth), rid)),
        "status",
        "CANCELLED");
  }
}
