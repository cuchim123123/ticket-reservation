package ecms.modules.planning.application.readmodel;

import java.util.UUID;

public record PublicSpeakerView(UUID id, String name, String bio, Boolean active) {}
