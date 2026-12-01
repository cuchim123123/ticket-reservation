package ecms.participation.application.commands.joinsessionwaitlist;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record JoinSessionWaitlistCommand(Principal actor, UUID eventId, UUID sessionId) {}
