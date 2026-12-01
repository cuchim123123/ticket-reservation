package ecms.participation.application.queries.eventwaitlistcounts;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class EventWaitlistCountsQueryHandler {
  private final WaitlistDao dao;
  private final Clock clock;

  public EventWaitlistCountsQueryHandler(WaitlistDao dao, Clock clock) {
    this.dao = dao;
    this.clock = clock;
  }

  public List<WaitlistCountView> execute(EventWaitlistCountsQuery input) {
    return dao.organizerCounts(input.actor(), input.eventId(), clock.instant());
  }
}
