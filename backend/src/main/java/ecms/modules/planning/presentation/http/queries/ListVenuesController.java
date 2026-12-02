package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.listvenues.ListVenuesQuery;
import ecms.modules.planning.application.queries.listvenues.ListVenuesQueryHandler;
import ecms.modules.planning.application.readmodel.VenueView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ListVenuesController {
  private final ListVenuesQueryHandler handler;

  public ListVenuesController(ListVenuesQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/venues")
  public Page<VenueView> execute(Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ListVenuesQuery(WebInput.principal(auth), WebInput.options(filters, "name")));
  }
}
