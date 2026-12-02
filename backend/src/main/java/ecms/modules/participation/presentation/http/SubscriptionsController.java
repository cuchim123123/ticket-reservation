package ecms.modules.participation.presentation.http;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.commands.subscribetoevent.*;
import ecms.modules.participation.application.commands.unsubscribefromevent.*;
import ecms.modules.participation.application.queries.listsubscribedevents.*;
import ecms.shared.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/subscriptions")
public class SubscriptionsController {
  private final SubscribeToEventHandler subscribe;
  private final UnsubscribeFromEventHandler unsubscribe;
  private final ListSubscribedEventsQueryHandler list;

  public SubscriptionsController(
      SubscribeToEventHandler subscribe,
      UnsubscribeFromEventHandler unsubscribe,
      ListSubscribedEventsQueryHandler list) {
    this.subscribe = subscribe;
    this.unsubscribe = unsubscribe;
    this.list = list;
  }

  @GetMapping
  public Page<EventSummaryView> list(
      Authentication auth, @RequestParam Map<String, String> filters) {
    return list.execute(
        new ListSubscribedEventsQuery(
            WebInput.principal(auth), WebInput.options(filters, "startsAt")));
  }

  @PutMapping("/{eid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void subscribe(Authentication auth, @PathVariable UUID eid) {
    subscribe.execute(new SubscribeToEventCommand(WebInput.principal(auth), eid));
  }

  @DeleteMapping("/{eid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void unsubscribe(Authentication auth, @PathVariable UUID eid) {
    unsubscribe.execute(new UnsubscribeFromEventCommand(WebInput.principal(auth), eid));
  }
}
