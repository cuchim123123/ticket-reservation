package ecms.modules.planning.application.queries.browseevents;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record BrowseEventsQuery(Principal viewer, ReadOptions options) {}
