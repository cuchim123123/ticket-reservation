package ecms.modules.participation.application.queries.listsubscribedevents;

import ecms.modules.participation.application.ports.dao.SubscribedEventsDao;
import ecms.shared.*;

public final class ListSubscribedEventsQueryHandler {
  private final SubscribedEventsDao dao;

  public ListSubscribedEventsQueryHandler(SubscribedEventsDao dao) {
    this.dao = dao;
  }

  public Page<EventSummaryView> execute(ListSubscribedEventsQuery input) {
    return dao.subscribedEvents(input.actor(), input.options());
  }
}
