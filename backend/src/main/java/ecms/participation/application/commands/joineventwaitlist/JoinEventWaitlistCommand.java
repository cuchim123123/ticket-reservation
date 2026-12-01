package ecms.participation.application.commands.joineventwaitlist;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public record JoinEventWaitlistCommand(Principal actor, UUID eventId) {}
