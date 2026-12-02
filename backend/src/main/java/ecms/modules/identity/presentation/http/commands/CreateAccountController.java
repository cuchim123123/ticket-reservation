package ecms.modules.identity.presentation.http.commands;

import ecms.modules.identity.application.commands.createaccount.CreateAccountCommand;
import ecms.modules.identity.application.commands.createaccount.CreateAccountHandler;
import ecms.modules.identity.application.model.AccountData;
import ecms.infrastructure.web.WebInput;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CreateAccountController {
  private final CreateAccountHandler handler;

  public CreateAccountController(CreateAccountHandler handler) {
    this.handler = handler;
  }

  @PostMapping("/users")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> execute(Authentication auth, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new CreateAccountCommand(
                WebInput.principal(auth),
                new AccountData(
                    body.email(),
                    body.displayName(),
                    body.role(),
                    body.active(),
                    body.password()))));
  }

  public record Body(
      String email, String displayName, String role, boolean active, String password) {}
}
