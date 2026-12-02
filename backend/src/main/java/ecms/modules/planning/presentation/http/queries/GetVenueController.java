package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.getvenue.GetVenueQuery;
import ecms.modules.planning.application.queries.getvenue.GetVenueQueryHandler;
import ecms.modules.planning.application.readmodel.VenueView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class GetVenueController {
  private final GetVenueQueryHandler handler;

  public GetVenueController(GetVenueQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/venues/{vid}")
  public VenueView execute(Authentication auth, @PathVariable UUID vid) {
    return handler.execute(new GetVenueQuery(WebInput.principal(auth), vid));
  }
}
