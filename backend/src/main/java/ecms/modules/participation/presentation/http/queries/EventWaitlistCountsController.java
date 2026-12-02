package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.eventwaitlistcounts.*;
import ecms.modules.participation.application.readmodel.WaitlistCountView;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public final class EventWaitlistCountsController {
  public record Counts(List<WaitlistCountView> entries) {}

  private final EventWaitlistCountsQueryHandler handler;

  public EventWaitlistCountsController(EventWaitlistCountsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/api/v1/organizer/events/{eid}/waitlist")
  public Counts counts(Authentication a, @PathVariable UUID eid) {
    return new Counts(handler.execute(new EventWaitlistCountsQuery(WebInput.principal(a), eid)));
  }
}
