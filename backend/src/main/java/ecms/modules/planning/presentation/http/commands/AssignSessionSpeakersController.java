package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersCommand;
import ecms.modules.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersHandler;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AssignSessionSpeakersController {
  private final AssignSessionSpeakersHandler handler;

  public AssignSessionSpeakersController(AssignSessionSpeakersHandler handler) {
    this.handler = handler;
  }

  @PutMapping("/organizer/events/{eid}/sessions/{sid}/speakers")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new AssignSessionSpeakersCommand(
                WebInput.principal(auth), eid, sid, body.speakerIds())));
  }

  public record Body(List<UUID> speakerIds) {}
}
