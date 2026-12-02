package ecms.modules.identity.presentation.http.commands;

import ecms.modules.identity.application.commands.updateprofile.*;
import ecms.infrastructure.web.WebInput;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public final class UpdateProfileController {
  public record ProfileInput(String displayName, String email, String currentPassword) {}

  private final UpdateProfileHandler handler;

  public UpdateProfileController(UpdateProfileHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/api/v1/auth/profile")
  public UpdateProfileHandler.Result update(Authentication auth, @RequestBody ProfileInput body) {
    return handler.execute(
        new UpdateProfileCommand(
            WebInput.principal(auth), body.displayName(), body.email(), body.currentPassword()));
  }
}
