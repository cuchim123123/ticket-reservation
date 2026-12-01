package ecms.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.commands.removebookmark.RemoveBookmarkCommand;
import ecms.participation.application.commands.removebookmark.RemoveBookmarkHandler;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RemoveBookmarkController {
  private final RemoveBookmarkHandler handler;

  public RemoveBookmarkController(RemoveBookmarkHandler handler) {
    this.handler = handler;
  }

  @DeleteMapping("/me/registrations/{rid}/bookmarks/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void execute(Authentication auth, @PathVariable UUID rid, @PathVariable UUID sid) {
    handler.execute(new RemoveBookmarkCommand(WebInput.principal(auth), rid, sid));
  }
}
