package ecms.modules.participation.application.queries.eventreport;

import ecms.shared.Principal;
import java.util.UUID;

public record EventReportQuery(Principal actor, UUID eid) {}
