package ecms.participation.application.commands.removebookmark;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record RemoveBookmarkCommand(Principal actor, UUID registrationId, UUID sessionId) {}
