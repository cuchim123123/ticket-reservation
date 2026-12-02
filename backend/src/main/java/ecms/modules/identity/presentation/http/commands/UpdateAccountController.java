package ecms.modules.identity.presentation.http.commands;

import ecms.modules.identity.application.commands.updateaccount.UpdateAccountCommand;
import ecms.modules.identity.application.commands.updateaccount.UpdateAccountHandler;
import ecms.modules.identity.application.model.AccountDataPatch;
import ecms.infrastructure.web.WebInput;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateAccountController {
  private final UpdateAccountHandler handler;

  public UpdateAccountController(UpdateAccountHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/users/{id}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID id,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateAccountCommand(
                WebInput.principal(auth),
                id,
                new AccountDataPatch(
                    WebInput.field(body, "email", v -> v.asText()),
                    WebInput.field(body, "displayName", v -> v.asText()),
                    WebInput.field(body, "role", v -> v.asText()),
                    WebInput.field(body, "active", v -> v.booleanValue())))));
  }
}
