package ecms.modules.participation.application;

import ecms.modules.participation.application.ports.repositories.EventNoticeRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public final class EventNoticeObserver {
  private static final Duration THREE_DAYS = Duration.ofHours(72);
  private static final Duration ONE_DAY = Duration.ofHours(24);
  private final EventNoticeRepository notices;

  public EventNoticeObserver(EventNoticeRepository notices) {
    this.notices = notices;
  }

  public void scheduled(UUID event, Instant start, Instant now) {
    notices.clearPending(event);
    Instant threeDays = start.minus(THREE_DAYS);
    Instant oneDay = start.minus(ONE_DAY);
    if (threeDays.isAfter(now))
      notices.schedule(event, start, "EVENT_REMINDER_3D", threeDays, oneDay);
    if (oneDay.isAfter(now)) notices.schedule(event, start, "EVENT_REMINDER_1D", oneDay, start);
  }

  public void transitioned(UUID event, String type, Instant now) {
    notices.clearPending(event);
    notices.recordTransition(event, type, now);
  }
}
