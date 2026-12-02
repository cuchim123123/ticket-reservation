package ecms.modules.planning.application.queries.organizercalendar;

import ecms.shared.Principal;
import java.time.Instant;

public record OrganizerCalendarQuery(Principal actor, Instant from, Instant to) {}
