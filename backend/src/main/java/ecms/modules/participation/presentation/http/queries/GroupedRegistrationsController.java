package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.groupedregistrations.*;
import ecms.modules.participation.application.readmodel.RegistrationGroup;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/registrations/groups")
public class GroupedRegistrationsController {
  private final GroupedRegistrationsQueryHandler handler;

  public GroupedRegistrationsController(GroupedRegistrationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/{view:current|history}")
  public Page<RegistrationGroup> groups(
      Authentication auth, @PathVariable String view, @RequestParam Map<String, String> options) {
    return handler.execute(
        new GroupedRegistrationsQuery(
            WebInput.principal(auth), view.equals("history"), WebInput.options(options, null)));
  }
}
