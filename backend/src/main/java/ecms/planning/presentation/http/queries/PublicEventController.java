package ecms.planning.presentation.http.queries;

import ecms.planning.application.queries.publicevent.PublicEventQuery;
import ecms.planning.application.queries.publicevent.PublicEventQueryHandler;
import ecms.planning.application.readmodel.EventSummaryView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PublicEventController {
  private final PublicEventQueryHandler handler;

  public PublicEventController(PublicEventQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/events/{eid}")
  public EventSummaryView execute(@PathVariable UUID eid) {
    return handler.execute(new PublicEventQuery(eid));
  }
}
