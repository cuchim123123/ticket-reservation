package ecms.modules.participation.application.readmodel;

import java.util.UUID;

public record RoomView(UUID id, String name, UUID venueId, Integer capacity, Boolean active) {}
