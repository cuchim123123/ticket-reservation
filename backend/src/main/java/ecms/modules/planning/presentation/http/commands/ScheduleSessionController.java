package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.schedulesession.ScheduleSessionCommand;
import ecms.modules.planning.application.commands.schedulesession.ScheduleSessionHandler;
import ecms.modules.planning.domain.valueobjects.Allocation;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ScheduleSessionController {
  private final ScheduleSessionHandler handler;

  public ScheduleSessionController(ScheduleSessionHandler handler) {
    this.handler = handler;
  }

  @PutMapping("/organizer/events/{eid}/sessions/{sid}/schedule")
  public Map<String, Object> execute(
      Authentication auth, @PathVariable UUID eid, @PathVariable UUID sid, @RequestBody Body body) {
    return Map.of(
        "id",
        handler.execute(
            new ScheduleSessionCommand(
                WebInput.principal(auth),
                eid,
                sid,
                new Allocation(
                    body.roomId(),
                    body.startsAt(),
                    body.endsAt(),
                    body.reservationOpensAt(),
                    body.reservationClosesAt()))));
  }

  public record Body(
      UUID roomId,
      Instant startsAt,
      Instant endsAt,
      Instant reservationOpensAt,
      Instant reservationClosesAt) {}
}
