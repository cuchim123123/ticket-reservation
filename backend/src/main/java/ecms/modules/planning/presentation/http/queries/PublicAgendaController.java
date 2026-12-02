package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.publicagenda.PublicAgendaQuery;
import ecms.modules.planning.application.queries.publicagenda.PublicAgendaQueryHandler;
import ecms.modules.planning.application.readmodel.EventDataView;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PublicAgendaController {
  private final PublicAgendaQueryHandler handler;

  public PublicAgendaController(PublicAgendaQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/events/{eid}/agenda")
  public EventDataView execute(
      Authentication auth,
      @PathVariable UUID eid,
      @RequestParam(required = false) LocalDate day,
      @RequestParam(required = false) UUID roomId,
      @RequestParam(required = false) String mode) {
    return handler.execute(new PublicAgendaQuery(WebInput.principal(auth), eid, day, roomId, mode));
  }
}
