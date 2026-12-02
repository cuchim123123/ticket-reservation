package ecms.modules.identity.presentation.http.queries;

import ecms.modules.identity.application.queries.getuser.GetUserQuery;
import ecms.modules.identity.application.queries.getuser.GetUserQueryHandler;
import ecms.modules.identity.application.readmodel.UserView;
import ecms.infrastructure.web.WebInput;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class GetUserController {
  private final GetUserQueryHandler handler;

  public GetUserController(GetUserQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/users/{uid}")
  public UserView execute(Authentication auth, @PathVariable UUID uid) {
    return handler.execute(new GetUserQuery(WebInput.principal(auth), uid));
  }
}
