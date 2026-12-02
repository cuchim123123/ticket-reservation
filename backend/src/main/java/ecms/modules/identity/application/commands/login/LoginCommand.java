package ecms.modules.identity.application.commands.login;

import static ecms.shared.BusinessFailure.*;

public record LoginCommand(String email, String password) {}
