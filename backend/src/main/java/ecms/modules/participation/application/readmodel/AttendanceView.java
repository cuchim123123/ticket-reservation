package ecms.modules.participation.application.readmodel;

import java.time.Instant;
import java.util.UUID;

public record AttendanceView(UUID staffId, Instant checkedInAt) {}
