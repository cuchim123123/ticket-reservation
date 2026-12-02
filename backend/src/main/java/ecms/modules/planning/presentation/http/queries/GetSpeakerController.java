package ecms.modules.planning.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.planning.application.queries.getspeaker.GetSpeakerQuery;
import ecms.modules.planning.application.queries.getspeaker.GetSpeakerQueryHandler;
import ecms.modules.planning.application.readmodel.SpeakerView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class GetSpeakerController {
  private final GetSpeakerQueryHandler handler;

  public GetSpeakerController(GetSpeakerQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/speakers/{speakerId}")
  public SpeakerView execute(Authentication auth, @PathVariable UUID speakerId) {
    return handler.execute(new GetSpeakerQuery(WebInput.principal(auth), speakerId));
  }
}
