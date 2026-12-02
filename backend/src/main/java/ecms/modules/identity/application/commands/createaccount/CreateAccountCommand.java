package ecms.modules.identity.application.commands.createaccount;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.identity.application.model.AccountData;
import ecms.shared.Principal;

public record CreateAccountCommand(Principal actor, AccountData data) {}
