package ecms.modules.planning.application.queries.listvenues;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record ListVenuesQuery(Principal actor, ReadOptions options) {}
