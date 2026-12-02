package ecms.modules.identity.presentation.http.queries;

import ecms.modules.identity.application.queries.currentuser.CurrentUserQuery;
import ecms.modules.identity.application.queries.currentuser.CurrentUserQueryHandler;
import ecms.modules.identity.application.readmodel.UserView;
import ecms.infrastructure.web.WebInput;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CurrentUserController {
  private final CurrentUserQueryHandler handler;

  public CurrentUserController(CurrentUserQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/auth/me")
  public UserView execute(Authentication auth) {
    return handler.execute(new CurrentUserQuery(WebInput.principal(auth)));
  }
}
