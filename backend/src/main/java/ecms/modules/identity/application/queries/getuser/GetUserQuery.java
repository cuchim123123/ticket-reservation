package ecms.modules.identity.application.queries.getuser;

import ecms.shared.Principal;
import java.util.UUID;

public record GetUserQuery(Principal actor, UUID uid) {}
