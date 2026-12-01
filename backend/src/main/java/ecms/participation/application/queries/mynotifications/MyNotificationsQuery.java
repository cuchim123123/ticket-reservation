package ecms.participation.application.queries.mynotifications;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record MyNotificationsQuery(Principal actor, ReadOptions options) {}
