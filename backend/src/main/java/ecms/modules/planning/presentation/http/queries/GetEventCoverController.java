package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.geteventcover.*;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public final class GetEventCoverController {
  private final GetEventCoverQueryHandler handler;

  public GetEventCoverController(GetEventCoverQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/api/v1/events/{eid}/cover")
  public ResponseEntity<byte[]> get(Authentication auth, @PathVariable UUID eid) {
    var cover = handler.execute(new GetEventCoverQuery(eid, WebInput.principal(auth)));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(cover.mediaType()))
        .header("X-Content-Type-Options", "nosniff")
        .body(cover.image());
  }
}
