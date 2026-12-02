package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.ownedsessions.OwnedSessionsQuery;
import ecms.modules.planning.application.queries.ownedsessions.OwnedSessionsQueryHandler;
import ecms.modules.planning.application.readmodel.OwnerSessionView;
import ecms.shared.Page;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class OwnedSessionsController {
  private final OwnedSessionsQueryHandler handler;

  public OwnedSessionsController(OwnedSessionsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events/{eid}/sessions")
  public Page<OwnerSessionView> execute(
      Authentication auth, @PathVariable UUID eid, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new OwnedSessionsQuery(
            WebInput.principal(auth), eid, WebInput.options(filters, "startsAt")));
  }
}
