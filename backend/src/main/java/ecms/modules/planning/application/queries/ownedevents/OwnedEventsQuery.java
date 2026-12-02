package ecms.modules.planning.application.queries.ownedevents;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record OwnedEventsQuery(Principal actor, ReadOptions options) {}
