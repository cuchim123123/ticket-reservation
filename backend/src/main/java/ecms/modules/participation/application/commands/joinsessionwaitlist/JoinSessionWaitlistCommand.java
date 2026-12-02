package ecms.modules.participation.application.commands.joinsessionwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record JoinSessionWaitlistCommand(Principal actor, UUID eventId, UUID sessionId) {}
