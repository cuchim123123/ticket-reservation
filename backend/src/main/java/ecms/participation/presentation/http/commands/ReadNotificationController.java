package ecms.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.commands.readnotification.ReadNotificationCommand;
import ecms.participation.application.commands.readnotification.ReadNotificationHandler;
import ecms.shared.BusinessFailure;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReadNotificationController {
  private final ReadNotificationHandler handler;

  public ReadNotificationController(ReadNotificationHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/me/notifications/{id}")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID id, @RequestBody Body body) {
    BusinessFailure.require(body.read(), "INVALID_INPUT", "Read marking is one-way.");
    return Map.of("id", handler.execute(new ReadNotificationCommand(WebInput.principal(auth), id)));
  }

  public record Body(boolean read) {}
}
