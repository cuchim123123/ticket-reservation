package ecms.planning.application.commands.removeeventcover;

import ecms.planning.application.model.*;
import ecms.planning.application.ports.dao.*;
import ecms.planning.application.ports.repositories.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record RemoveEventCoverCommand(Principal actor, UUID eventId) {}
