package ecms.modules.participation.application.model;

import java.time.Instant;
import java.util.UUID;

public record EventScheduleConflict(
    UUID id, String title, Instant startsAt, Instant endsAt, String timezone) {}
