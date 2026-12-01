package ecms.participation.presentation.http.queries;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.queries.myagenda.MyAgendaQuery;
import ecms.participation.application.queries.myagenda.MyAgendaQueryHandler;
import ecms.participation.application.readmodel.AgendaEntryView;
import ecms.shared.Page;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MyAgendaController {
  private final MyAgendaQueryHandler handler;

  public MyAgendaController(MyAgendaQueryHandler handler) {
    this.handler = handler;
  }

  @GetMapping("/me/agenda")
  public Page<AgendaEntryView> execute(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return handler.execute(
        new MyAgendaQuery(WebInput.principal(auth), WebInput.options(filters, "startsAt")));
  }
}
