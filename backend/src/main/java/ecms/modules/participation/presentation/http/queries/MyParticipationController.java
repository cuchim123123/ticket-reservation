package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.myparticipation.MyParticipationQuery;
import ecms.modules.participation.application.queries.myparticipation.MyParticipationQueryHandler;
import ecms.modules.participation.application.readmodel.MyDataView;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyParticipationController {
  private final MyParticipationQueryHandler handler;

  public MyParticipationController(MyParticipationQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/participation")
  public MyDataView execute(Authentication auth) {
    return handler.execute(new MyParticipationQuery(WebInput.principal(auth)));
  }
}
