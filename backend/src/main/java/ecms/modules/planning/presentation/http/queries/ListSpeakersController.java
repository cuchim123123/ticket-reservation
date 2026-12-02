package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.listspeakers.ListSpeakersQuery;
import ecms.modules.planning.application.queries.listspeakers.ListSpeakersQueryHandler;
import ecms.modules.planning.application.readmodel.SpeakerView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ListSpeakersController {
  private final ListSpeakersQueryHandler handler;

  public ListSpeakersController(ListSpeakersQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/speakers")
  public Page<SpeakerView> execute(Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ListSpeakersQuery(WebInput.principal(auth), WebInput.options(filters, "name")));
  }
}
