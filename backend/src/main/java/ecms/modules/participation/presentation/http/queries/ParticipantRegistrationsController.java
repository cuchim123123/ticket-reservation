package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.participantregistrations.ParticipantRegistrationsQuery;
import ecms.modules.participation.application.queries.participantregistrations.ParticipantRegistrationsQueryHandler;
import ecms.modules.participation.application.readmodel.OperatorRegistrationView;
import ecms.shared.Page;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ParticipantRegistrationsController {
  private final ParticipantRegistrationsQueryHandler handler;

  public ParticipantRegistrationsController(ParticipantRegistrationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/operations/events/{eid}/registrations")
  public Page<OperatorRegistrationView> execute(
      Authentication auth, @PathVariable UUID eid, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ParticipantRegistrationsQuery(
            WebInput.principal(auth), eid, WebInput.options(filters, "-registeredAt")));
  }
}
