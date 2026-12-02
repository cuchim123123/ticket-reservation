package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.deskevent.DeskEventQuery;
import ecms.modules.planning.application.queries.deskevent.DeskEventQueryHandler;
import ecms.modules.planning.application.readmodel.EventDataView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class DeskEventController {
  private final DeskEventQueryHandler handler;

  public DeskEventController(DeskEventQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/operations/events/{eid}")
  public EventDataView execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new DeskEventQuery(WebInput.principal(auth), eid));
  }
}
