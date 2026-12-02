package ecms.modules.participation.application.ports.dao;

import ecms.shared.*;

public interface SubscribedEventsDao {
  Page<EventSummaryView> subscribedEvents(Principal actor, ReadOptions options);
}
