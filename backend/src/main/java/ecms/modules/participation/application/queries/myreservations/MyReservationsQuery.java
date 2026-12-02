package ecms.modules.participation.application.queries.myreservations;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record MyReservationsQuery(Principal actor, ReadOptions options) {}
