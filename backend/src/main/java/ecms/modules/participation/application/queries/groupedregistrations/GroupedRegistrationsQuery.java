package ecms.modules.participation.application.queries.groupedregistrations;

import ecms.shared.*;

public record GroupedRegistrationsQuery(Principal actor, boolean history, ReadOptions options) {}
