package ecms.modules.identity.application.queries.listusers;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record ListUsersQuery(Principal actor, ReadOptions options) {}
