package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.organizercalendar.*;
import ecms.modules.planning.application.readmodel.CalendarEntry;
import java.time.Instant;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public final class OrganizerCalendarController {
  public record CalendarResponse(List<CalendarEntry> entries) {}

  private final OrganizerCalendarQueryHandler handler;

  public OrganizerCalendarController(OrganizerCalendarQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/api/v1/organizer/calendar")
  public CalendarResponse get(
      Authentication auth, @RequestParam Instant from, @RequestParam Instant to) {
    return new CalendarResponse(
        handler.execute(new OrganizerCalendarQuery(WebInput.principal(auth), from, to)));
  }
}
