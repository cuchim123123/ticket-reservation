package ecms.participation.application.commands.readnotification;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record ReadNotificationCommand(Principal actor, UUID id) {}
