package ecms.modules.participation.application.queries.myregistrations;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record MyRegistrationsQuery(Principal actor, ReadOptions options) {}
