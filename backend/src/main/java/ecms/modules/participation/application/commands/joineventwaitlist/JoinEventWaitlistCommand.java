package ecms.modules.participation.application.commands.joineventwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record JoinEventWaitlistCommand(Principal actor, UUID eventId) {}
