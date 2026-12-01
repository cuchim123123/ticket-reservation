package ecms.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.planning.application.queries.ownedevents.OwnedEventsQuery;
import ecms.planning.application.queries.ownedevents.OwnedEventsQueryHandler;
import ecms.planning.application.readmodel.EventSummaryView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class OwnedEventsController {
  private final OwnedEventsQueryHandler handler;

  public OwnedEventsController(OwnedEventsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events")
  public Page<EventSummaryView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new OwnedEventsQuery(WebInput.principal(auth), WebInput.options(filters, "startsAt")));
  }
}
