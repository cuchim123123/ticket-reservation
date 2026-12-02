package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.assigneventstaff.AssignEventStaffCommand;
import ecms.modules.planning.application.commands.assigneventstaff.AssignEventStaffHandler;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AssignEventStaffController {
  private final AssignEventStaffHandler handler;

  public AssignEventStaffController(AssignEventStaffHandler handler) {
    this.handler = handler;
  }

  @PutMapping("/organizer/events/{eid}/staff")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new AssignEventStaffCommand(WebInput.principal(auth), eid, body.staffIds())));
  }

  public record Body(List<UUID> staffIds) {}
}
