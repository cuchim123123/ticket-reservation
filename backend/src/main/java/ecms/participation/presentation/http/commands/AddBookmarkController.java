package ecms.participation.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.commands.addbookmark.AddBookmarkCommand;
import ecms.participation.application.commands.addbookmark.AddBookmarkHandler;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AddBookmarkController {
  private final AddBookmarkHandler handler;

  public AddBookmarkController(AddBookmarkHandler handler) {
    this.handler = handler;
  }

  @PutMapping("/me/registrations/{rid}/bookmarks/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void execute(Authentication auth, @PathVariable UUID rid, @PathVariable UUID sid) {
    handler.execute(new AddBookmarkCommand(WebInput.principal(auth), rid, sid));
  }
}
