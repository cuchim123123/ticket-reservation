package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.ownedsession.OwnedSessionQuery;
import ecms.modules.planning.application.queries.ownedsession.OwnedSessionQueryHandler;
import ecms.modules.planning.application.readmodel.OwnerSessionView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class OwnedSessionController {
  private final OwnedSessionQueryHandler handler;

  public OwnedSessionController(OwnedSessionQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events/{eid}/sessions/{sid}")
  public OwnerSessionView execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid) {
    return handler.execute(new OwnedSessionQuery(WebInput.principal(auth), eid, sid));
  }
}
