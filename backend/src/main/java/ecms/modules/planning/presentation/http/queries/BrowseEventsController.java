package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.browseevents.BrowseEventsQuery;
import ecms.modules.planning.application.queries.browseevents.BrowseEventsQueryHandler;
import ecms.shared.EventSummaryView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class BrowseEventsController {
  private final BrowseEventsQueryHandler handler;

  public BrowseEventsController(BrowseEventsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/events")
  public Page<EventSummaryView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new BrowseEventsQuery(WebInput.principal(auth), WebInput.options(filters, "startsAt")));
  }
}
