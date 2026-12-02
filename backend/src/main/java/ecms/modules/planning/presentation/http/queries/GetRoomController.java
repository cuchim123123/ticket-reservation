package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.getroom.GetRoomQuery;
import ecms.modules.planning.application.queries.getroom.GetRoomQueryHandler;
import ecms.modules.planning.application.readmodel.RoomView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class GetRoomController {
  private final GetRoomQueryHandler handler;

  public GetRoomController(GetRoomQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/rooms/{roomId}")
  public RoomView execute(Authentication auth, @PathVariable UUID roomId) {
    return handler.execute(new GetRoomQuery(WebInput.principal(auth), roomId));
  }
}
