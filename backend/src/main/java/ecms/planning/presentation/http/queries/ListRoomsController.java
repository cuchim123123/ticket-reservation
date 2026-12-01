package ecms.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.planning.application.queries.listrooms.ListRoomsQuery;
import ecms.planning.application.queries.listrooms.ListRoomsQueryHandler;
import ecms.planning.application.readmodel.RoomView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ListRoomsController {
  private final ListRoomsQueryHandler handler;

  public ListRoomsController(ListRoomsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/rooms")
  public Page<RoomView> execute(Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new ListRoomsQuery(WebInput.principal(auth), WebInput.options(filters, "name")));
  }
}
