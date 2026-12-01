package ecms.participation.application.readmodel;

import java.util.UUID;

public record AgendaEntryView(
    UUID eventId, SessionView session, Boolean reserved, Boolean bookmarked, Boolean available) {}
