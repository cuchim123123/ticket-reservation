package ecms.modules.identity.application.readmodel;

import java.util.UUID;

public record UserView(UUID id, String email, String displayName, String role, Boolean active) {}
