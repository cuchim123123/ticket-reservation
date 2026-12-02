package ecms.bootstrap;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.commands.subscribetoevent.*;
import ecms.modules.participation.application.commands.unsubscribefromevent.*;
import ecms.modules.participation.application.ports.dao.RegistrationGroupsDao;
import ecms.modules.participation.application.ports.repositories.SubscriptionRepository;
import ecms.modules.participation.application.queries.groupedregistrations.GroupedRegistrationsQueryHandler;
import ecms.modules.participation.application.queries.listsubscribedevents.*;
import ecms.modules.planning.infrastructure.persistence.dao.JdbcPlanningRead;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import org.springframework.context.annotation.*;

@Configuration
public class SubscriptionUseCases {
  @Bean
  GroupedRegistrationsQueryHandler groupedRegistrations(RegistrationGroupsDao dao, Clock clock) {
    return new GroupedRegistrationsQueryHandler(dao, clock);
  }

  @Bean
  SubscribeToEventHandler subscribe(
      ActorAccess a, PlanningFacts p, SubscriptionRepository s, TransactionRunner tx, Clock clock) {
    return new SubscribeToEventHandler(a, p, s, tx, clock);
  }

  @Bean
  UnsubscribeFromEventHandler unsubscribe(
      ActorAccess a, PlanningFacts p, SubscriptionRepository s, TransactionRunner tx) {
    return new UnsubscribeFromEventHandler(a, p, s, tx);
  }

  @Bean
  ListSubscribedEventsQueryHandler subscribedEvents(JdbcPlanningRead planning) {
    return new ListSubscribedEventsQueryHandler(planning::subscribedEvents);
  }
}
