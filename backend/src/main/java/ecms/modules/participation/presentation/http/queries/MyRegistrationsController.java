package ecms.modules.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.queries.myregistrations.MyRegistrationsQuery;
import ecms.modules.participation.application.queries.myregistrations.MyRegistrationsQueryHandler;
import ecms.modules.participation.application.readmodel.RegistrationDetailView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyRegistrationsController {
  private final MyRegistrationsQueryHandler handler;

  public MyRegistrationsController(MyRegistrationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/registrations")
  public Page<RegistrationDetailView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new MyRegistrationsQuery(
            WebInput.principal(auth), WebInput.options(filters, "-registeredAt")));
  }
}
