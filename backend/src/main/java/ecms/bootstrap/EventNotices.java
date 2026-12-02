package ecms.bootstrap;

import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.EventNoticeObserver;
import ecms.modules.participation.application.commands.markallnoticesread.MarkAllNoticesReadHandler;
import ecms.modules.participation.application.commands.marknoticesread.MarkNoticesReadHandler;
import ecms.modules.participation.application.ports.dao.InboxDao;
import ecms.modules.participation.application.ports.repositories.EventNoticeRepository;
import ecms.modules.participation.application.ports.repositories.InboxRepository;
import ecms.modules.participation.application.queries.inbox.InboxQueryHandler;
import ecms.modules.participation.application.queries.unreadcount.UnreadCountQueryHandler;
import ecms.modules.planning.application.EventLifecycleObserver;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
public class EventNotices {
  @Bean
  EventLifecycleObserver eventNoticeObserver(EventNoticeRepository repository) {
    var observer = new EventNoticeObserver(repository);
    return event -> {
      switch (event.kind()) {
        case SCHEDULED -> observer.scheduled(event.eventId(), event.startsAt(), event.occurredAt());
        case STARTED -> observer.transitioned(event.eventId(), "EVENT_STARTED", event.occurredAt());
        case CANCELLED ->
            observer.transitioned(event.eventId(), "EVENT_CANCELLED", event.occurredAt());
      }
    };
  }

  @Bean
  InboxQueryHandler inboxQuery(InboxDao dao) {
    return new InboxQueryHandler(dao);
  }

  @Bean
  UnreadCountQueryHandler unreadCount(InboxDao dao) {
    return new UnreadCountQueryHandler(dao);
  }

  @Bean
  MarkNoticesReadHandler markNoticesRead(
      InboxRepository r, ActorAccess a, TransactionRunner tx, Clock c) {
    return new MarkNoticesReadHandler(r, a, tx, c);
  }

  @Bean
  MarkAllNoticesReadHandler markAllNoticesRead(
      InboxRepository r, ActorAccess a, TransactionRunner tx, Clock c) {
    return new MarkAllNoticesReadHandler(r, a, tx, c);
  }

  @Bean
  @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
      name = "ecms.reminders-enabled",
      matchIfMissing = true)
  ReminderWorker reminderWorker(
      EventNoticeRepository repository, TransactionRunner tx, Clock clock) {
    return new ReminderWorker(repository, tx, clock);
  }

  public record ReminderWorker(
      EventNoticeRepository repository, TransactionRunner tx, Clock clock) {
    private static final int BATCH_SIZE = 16;
    private static final int RETRY_DELAY_MS = 5000;

    @Scheduled(fixedDelay = RETRY_DELAY_MS)
    public void process() {
      for (int i = 0; i < BATCH_SIZE; i++)
        if (!tx.required(() -> repository.processReminder(clock.instant()))) break;
    }
  }
}
