package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.assignedevents.AssignedEventsQuery;
import ecms.modules.planning.application.queries.assignedevents.AssignedEventsQueryHandler;
import ecms.shared.EventSummaryView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AssignedEventsController {
  private final AssignedEventsQueryHandler handler;

  public AssignedEventsController(AssignedEventsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/operations/events")
  public Page<EventSummaryView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new AssignedEventsQuery(WebInput.principal(auth), WebInput.options(filters, "startsAt")));
  }
}
