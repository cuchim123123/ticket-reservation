package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.assignedstaff.AssignedStaffQuery;
import ecms.modules.planning.application.queries.assignedstaff.AssignedStaffQueryHandler;
import ecms.modules.planning.application.readmodel.UserView;
import ecms.shared.Page;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AssignedStaffController {
  private final AssignedStaffQueryHandler handler;

  public AssignedStaffController(AssignedStaffQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events/{eid}/staff")
  public Page<UserView> execute(
      Authentication auth, @PathVariable UUID eid, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new AssignedStaffQuery(
            WebInput.principal(auth), eid, WebInput.options(filters, "displayName")));
  }
}
