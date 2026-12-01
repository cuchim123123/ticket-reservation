package ecms.shared;

import java.io.Serializable;
import java.util.UUID;

public record Principal(UUID id, long sessionVersion) implements Serializable {}
