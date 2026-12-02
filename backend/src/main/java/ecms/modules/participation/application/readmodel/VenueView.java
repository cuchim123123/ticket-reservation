package ecms.modules.participation.application.readmodel;

import java.util.UUID;

public record VenueView(UUID id, String name, String address, Boolean active) {}
