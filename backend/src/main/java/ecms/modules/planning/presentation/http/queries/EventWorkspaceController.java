package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.eventworkspace.EventWorkspaceQuery;
import ecms.modules.planning.application.queries.eventworkspace.EventWorkspaceQueryHandler;
import ecms.modules.planning.application.readmodel.WorkspaceView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EventWorkspaceController {
  private final EventWorkspaceQueryHandler handler;

  public EventWorkspaceController(EventWorkspaceQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events/{eid}")
  public WorkspaceView execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new EventWorkspaceQuery(WebInput.principal(auth), eid));
  }
}
