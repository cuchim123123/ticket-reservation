package ecms.modules.planning.application.queries.listrooms;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record ListRoomsQuery(Principal actor, ReadOptions options) {}
