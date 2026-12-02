package ecms.modules.participation.application.queries.myregistration;

import ecms.shared.Principal;
import java.util.UUID;

public record MyRegistrationQuery(Principal actor, UUID rid) {}
