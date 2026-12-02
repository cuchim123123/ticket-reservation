package ecms.modules.participation.application.commands.cancelregistration;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record CancelRegistrationCommand(Principal actor, UUID registrationId) {}
