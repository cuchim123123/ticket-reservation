package ecms.participation.application.queries.eventwaitlistcounts;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record EventWaitlistCountsQuery(Principal actor, UUID eventId) {}
