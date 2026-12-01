package ecms.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.queries.eventreport.EventReportQuery;
import ecms.participation.application.queries.eventreport.EventReportQueryHandler;
import ecms.participation.application.readmodel.ReportView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EventReportController {
  private final EventReportQueryHandler handler;

  public EventReportController(EventReportQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/organizer/events/{eid}/report")
  public ReportView execute(Authentication auth, @PathVariable UUID eid) {
    return handler.execute(new EventReportQuery(WebInput.principal(auth), eid));
  }
}
