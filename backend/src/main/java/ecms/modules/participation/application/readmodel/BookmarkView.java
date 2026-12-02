package ecms.modules.participation.application.readmodel;

import java.util.UUID;

public record BookmarkView(UUID registrationId, UUID sessionId, UUID eventId) {}
