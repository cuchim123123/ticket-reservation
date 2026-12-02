package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.publicevent.PublicEventQuery;
import ecms.modules.planning.application.queries.publicevent.PublicEventQueryHandler;
import ecms.shared.EventSummaryView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PublicEventController {
  private final PublicEventQueryHandler handler;

  public PublicEventController(PublicEventQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/events/{eid}")
  public EventSummaryView execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new PublicEventQuery(WebInput.principal(auth), eid));
  }
}
