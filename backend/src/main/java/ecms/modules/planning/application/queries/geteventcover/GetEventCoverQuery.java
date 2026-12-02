package ecms.modules.planning.application.queries.geteventcover;

import ecms.modules.planning.application.model.*;
import ecms.modules.planning.application.ports.dao.*;
import ecms.modules.planning.application.ports.repositories.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record GetEventCoverQuery(UUID eventId, Principal viewer) {}
