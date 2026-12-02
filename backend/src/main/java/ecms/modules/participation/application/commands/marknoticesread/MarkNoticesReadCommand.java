package ecms.modules.participation.application.commands.marknoticesread;

import ecms.shared.*;
import java.util.*;

public record MarkNoticesReadCommand(Principal actor, List<UUID> ids) {
  public MarkNoticesReadCommand {
    BusinessFailure.require(
        ids != null
            && !ids.isEmpty()
            && ids.size() <= 100
            && ids.stream().noneMatch(Objects::isNull),
        "INVALID_INPUT",
        "Choose between 1 and 100 notices.");
    ids = List.copyOf(ids);
  }
}
