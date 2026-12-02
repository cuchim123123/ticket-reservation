package ecms.modules.participation.application.queries.eventwaitlistcounts;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record EventWaitlistCountsQuery(Principal actor, UUID eventId) {}
