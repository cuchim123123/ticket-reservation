package ecms.participation.application.commands.leaveeventwaitlist;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record LeaveEventWaitlistCommand(Principal actor, UUID eventId) {}
