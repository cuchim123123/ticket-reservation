package ecms.modules.planning.presentation.http.commands;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.commands.removeeventcover.*;
import ecms.modules.planning.application.commands.replaceeventcover.*;
import ecms.modules.planning.presentation.http.dto.CoverUpload;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/organizer/events/{eid}/cover")
public final class EventCoverController {
  private final ReplaceEventCoverHandler replace;
  private final RemoveEventCoverHandler remove;

  public EventCoverController(ReplaceEventCoverHandler replace, RemoveEventCoverHandler remove) {
    this.replace = replace;
    this.remove = remove;
  }

  @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void upload(
      Authentication auth, @PathVariable UUID eid, @RequestPart("image") MultipartFile image) {
    replace.execute(
        new ReplaceEventCoverCommand(WebInput.principal(auth), eid, CoverUpload.read(image)));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remove(Authentication auth, @PathVariable UUID eid) {
    remove.execute(new RemoveEventCoverCommand(WebInput.principal(auth), eid));
  }
}
