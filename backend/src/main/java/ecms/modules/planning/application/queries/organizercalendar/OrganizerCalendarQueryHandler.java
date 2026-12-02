package ecms.modules.planning.application.queries.organizercalendar;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ports.dao.OrganizerCalendarDao;
import ecms.modules.planning.application.readmodel.CalendarEntry;
import java.time.Duration;
import java.util.List;

public final class OrganizerCalendarQueryHandler {
  private final OrganizerCalendarDao dao;

  public OrganizerCalendarQueryHandler(OrganizerCalendarDao dao) {
    this.dao = dao;
  }

  public List<CalendarEntry> execute(OrganizerCalendarQuery input) {
    require(
        input.from() != null
            && input.to() != null
            && input.to().isAfter(input.from())
            && Duration.between(input.from(), input.to()).compareTo(Duration.ofDays(45)) <= 0,
        "INVALID_REQUEST",
        "Choose a calendar range of up to 45 days.");
    return dao.entries(input.actor(), input.from(), input.to());
  }
}
