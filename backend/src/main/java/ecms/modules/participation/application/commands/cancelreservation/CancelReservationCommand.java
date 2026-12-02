package ecms.modules.participation.application.commands.cancelreservation;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record CancelReservationCommand(Principal actor, UUID reservationId) {}
