package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.updatesession.UpdateSessionCommand;
import ecms.modules.planning.application.commands.updatesession.UpdateSessionHandler;
import ecms.modules.planning.application.model.SessionDetailsPatch;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UpdateSessionController {
  private final UpdateSessionHandler handler;

  public UpdateSessionController(UpdateSessionHandler handler) {
    this.handler = handler;
  }

  @PatchMapping("/organizer/events/{eid}/sessions/{sid}")
  public Map<String, Object> execute(
      Authentication auth,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestBody com.fasterxml.jackson.databind.JsonNode body) {
    return Map.of(
        "id",
        handler.execute(
            new UpdateSessionCommand(
                WebInput.principal(auth),
                eid,
                sid,
                new SessionDetailsPatch(
                    WebInput.field(body, "title", v -> v.asText()),
                    WebInput.field(body, "description", v -> v.asText()),
                    WebInput.field(body, "mode", v -> v.asText()),
                    WebInput.field(body, "capacity", v -> v.intValue())))));
  }
}
