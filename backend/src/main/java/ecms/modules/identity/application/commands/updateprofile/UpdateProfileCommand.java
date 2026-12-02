package ecms.modules.identity.application.commands.updateprofile;

import ecms.shared.Principal;

public record UpdateProfileCommand(
    Principal actor, String displayName, String email, String currentPassword) {}
