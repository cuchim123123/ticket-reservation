package ecms.identity.application.commands.updateaccount;

import static ecms.shared.BusinessFailure.*;

import ecms.identity.application.model.AccountDataPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateAccountCommand(Principal actor, UUID id, AccountDataPatch change) {}
