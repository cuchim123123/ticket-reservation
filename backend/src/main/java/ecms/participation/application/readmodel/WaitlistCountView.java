package ecms.participation.application.readmodel;

import java.util.UUID;

public record WaitlistCountView(UUID sessionId, int count) {}
