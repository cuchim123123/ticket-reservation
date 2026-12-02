package ecms.modules.planning.application.ports.dao;

import ecms.modules.planning.application.readmodel.CalendarEntry;
import ecms.shared.Principal;
import java.time.Instant;
import java.util.List;

public interface OrganizerCalendarDao {
  List<CalendarEntry> entries(Principal actor, Instant from, Instant to);
}
