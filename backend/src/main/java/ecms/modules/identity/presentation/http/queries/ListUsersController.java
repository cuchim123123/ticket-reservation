package ecms.modules.identity.presentation.http.queries;

import ecms.modules.identity.application.queries.listusers.ListUsersQuery;
import ecms.modules.identity.application.queries.listusers.ListUsersQueryHandler;
import ecms.modules.identity.application.readmodel.UserView;
import ecms.infrastructure.web.WebInput;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ListUsersController {
  private final ListUsersQueryHandler handler;

  public ListUsersController(ListUsersQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/users")
  public Page<UserView> execute(Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ListUsersQuery(WebInput.principal(auth), WebInput.options(filters, "displayName")));
  }
}
