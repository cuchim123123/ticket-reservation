package ecms.participation.application.commands.addbookmark;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record AddBookmarkCommand(Principal actor, UUID registrationId, UUID sessionId) {}
