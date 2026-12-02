package ecms.modules.participation.presentation.http;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.markallnoticesread.*;
import ecms.modules.participation.application.commands.marknoticesread.*;
import ecms.modules.participation.application.queries.inbox.*;
import ecms.modules.participation.application.queries.unreadcount.*;
import ecms.modules.participation.application.readmodel.InboxPage;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/notifications")
public class InboxController {
  private final InboxQueryHandler inbox;
  private final UnreadCountQueryHandler unread;
  private final MarkNoticesReadHandler read;
  private final MarkAllNoticesReadHandler readAll;

  public InboxController(
      InboxQueryHandler inbox,
      UnreadCountQueryHandler unread,
      MarkNoticesReadHandler read,
      MarkAllNoticesReadHandler readAll) {
    this.inbox = inbox;
    this.unread = unread;
    this.read = read;
    this.readAll = readAll;
  }

  @GetMapping
  public InboxPage inbox(
      Authentication auth,
      @RequestParam(defaultValue = "20") int limit,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "false") boolean unread) {
    return inbox.execute(new InboxQuery(WebInput.principal(auth), unread, limit, cursor));
  }

  @GetMapping("/unread-count")
  public UnreadCountQueryHandler.Result unread(Authentication auth) {
    return unread.execute(new UnreadCountQuery(WebInput.principal(auth)));
  }

  public record ReadBody(List<UUID> ids) {}

  @PatchMapping("/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void read(Authentication auth, @RequestBody ReadBody body) {
    read.execute(new MarkNoticesReadCommand(WebInput.principal(auth), body.ids()));
  }

  @PatchMapping("/read-all")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void readAll(Authentication auth) {
    readAll.execute(new MarkAllNoticesReadCommand(WebInput.principal(auth)));
  }
}
