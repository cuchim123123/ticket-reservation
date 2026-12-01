package ecms.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.queries.mynotifications.MyNotificationsQuery;
import ecms.participation.application.queries.mynotifications.MyNotificationsQueryHandler;
import ecms.participation.application.readmodel.NoticeView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyNotificationsController {
  private final MyNotificationsQueryHandler handler;

  public MyNotificationsController(MyNotificationsQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/notifications")
  public Page<NoticeView> execute(Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new MyNotificationsQuery(
            WebInput.principal(auth), WebInput.options(filters, "-createdAt")));
  }
}
