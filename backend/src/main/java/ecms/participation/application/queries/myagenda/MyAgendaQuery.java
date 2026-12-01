package ecms.participation.application.queries.myagenda;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;

public record MyAgendaQuery(Principal actor, ReadOptions options) {}
