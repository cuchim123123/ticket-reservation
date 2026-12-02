package ecms.modules.participation.application.commands.leavesessionwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record LeaveSessionWaitlistCommand(Principal actor, UUID eventId, UUID sessionId) {}
