package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.myregistration.MyRegistrationQuery;
import ecms.modules.participation.application.queries.myregistration.MyRegistrationQueryHandler;
import ecms.modules.participation.application.readmodel.RegistrationDetailView;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyRegistrationController {
  private final MyRegistrationQueryHandler handler;

  public MyRegistrationController(MyRegistrationQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/registrations/{rid}")
  public RegistrationDetailView execute(Authentication auth, @PathVariable UUID rid) {
    return handler.execute(new MyRegistrationQuery(WebInput.principal(auth), rid));
  }
}
