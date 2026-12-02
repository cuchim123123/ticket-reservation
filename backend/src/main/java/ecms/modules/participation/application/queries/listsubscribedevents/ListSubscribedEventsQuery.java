package ecms.modules.participation.application.queries.listsubscribedevents;

import ecms.shared.*;

public record ListSubscribedEventsQuery(Principal actor, ReadOptions options) {}
