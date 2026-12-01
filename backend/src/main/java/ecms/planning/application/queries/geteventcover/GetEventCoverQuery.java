package ecms.planning.application.queries.geteventcover;

import ecms.planning.application.model.*;
import ecms.planning.application.ports.dao.*;
import ecms.planning.application.ports.repositories.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record GetEventCoverQuery(UUID eventId, Principal viewer) {}
