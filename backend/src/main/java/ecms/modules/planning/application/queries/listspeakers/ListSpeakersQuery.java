package ecms.modules.planning.application.queries.listspeakers;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record ListSpeakersQuery(Principal actor, ReadOptions options) {}
