package ecms.modules.planning.application.queries.assignedevents;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record AssignedEventsQuery(Principal actor, ReadOptions options) {}
