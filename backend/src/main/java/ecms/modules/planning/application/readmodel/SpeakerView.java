package ecms.modules.planning.application.readmodel;

import java.util.UUID;

public record SpeakerView(UUID id, String name, String bio, Boolean active, String contactEmail) {}
