package ecms.modules.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.joineventwaitlist.*;
import ecms.modules.participation.application.commands.joinsessionwaitlist.*;
import ecms.modules.participation.application.commands.leaveeventwaitlist.*;
import ecms.modules.participation.application.commands.leavesessionwaitlist.*;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/waitlist/events/{eid}")
public final class WaitlistController {
  private final JoinEventWaitlistHandler joinEvent;
  private final JoinSessionWaitlistHandler joinSession;
  private final LeaveEventWaitlistHandler leaveEvent;
  private final LeaveSessionWaitlistHandler leaveSession;

  public WaitlistController(
      JoinEventWaitlistHandler joinEvent,
      JoinSessionWaitlistHandler joinSession,
      LeaveEventWaitlistHandler leaveEvent,
      LeaveSessionWaitlistHandler leaveSession) {
    this.joinEvent = joinEvent;
    this.joinSession = joinSession;
    this.leaveEvent = leaveEvent;
    this.leaveSession = leaveSession;
  }

  @PutMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void joinEvent(Authentication a, @PathVariable UUID eid) {
    joinEvent.execute(new JoinEventWaitlistCommand(WebInput.principal(a), eid));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void leaveEvent(Authentication a, @PathVariable UUID eid) {
    leaveEvent.execute(new LeaveEventWaitlistCommand(WebInput.principal(a), eid));
  }

  @PutMapping("/sessions/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void joinSession(Authentication a, @PathVariable UUID eid, @PathVariable UUID sid) {
    joinSession.execute(new JoinSessionWaitlistCommand(WebInput.principal(a), eid, sid));
  }

  @DeleteMapping("/sessions/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void leaveSession(Authentication a, @PathVariable UUID eid, @PathVariable UUID sid) {
    leaveSession.execute(new LeaveSessionWaitlistCommand(WebInput.principal(a), eid, sid));
  }
}
