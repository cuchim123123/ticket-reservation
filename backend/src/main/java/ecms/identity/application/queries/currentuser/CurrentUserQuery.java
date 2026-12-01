package ecms.identity.application.queries.currentuser;

import ecms.shared.Principal;

public record CurrentUserQuery(Principal actor) {}
