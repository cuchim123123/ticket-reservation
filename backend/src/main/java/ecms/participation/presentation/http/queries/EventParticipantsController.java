package ecms.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.queries.eventparticipants.EventParticipantsQuery;
import ecms.participation.application.queries.eventparticipants.EventParticipantsQueryHandler;
import ecms.participation.application.readmodel.ParticipantsView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EventParticipantsController {
  private final EventParticipantsQueryHandler handler;

  public EventParticipantsController(EventParticipantsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/operations/events/{eid}/participants")
  public ParticipantsView execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new EventParticipantsQuery(WebInput.principal(auth), eid));
  }
}
