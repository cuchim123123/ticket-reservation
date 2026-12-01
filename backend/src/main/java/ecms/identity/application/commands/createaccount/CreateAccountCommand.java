package ecms.identity.application.commands.createaccount;

import static ecms.shared.BusinessFailure.*;

import ecms.identity.application.model.AccountData;
import ecms.shared.Principal;

public record CreateAccountCommand(Principal actor, AccountData data) {}
