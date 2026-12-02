package ecms;

import static org.junit.jupiter.api.Assertions.*;

import ecms.modules.participation.domain.entities.Registration;
import ecms.modules.participation.domain.policies.AdmissionPolicy;
import ecms.modules.participation.domain.policies.AttendancePolicy;
import ecms.modules.planning.domain.entities.Event;
import ecms.modules.planning.domain.valueobjects.EventDetails;
import ecms.shared.BusinessFailure;
import ecms.shared.EventStatus;
import ecms.shared.SessionStatus;
import ecms.shared.TimeRange;
import ecms.shared.Values;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DomainTest {
  private final Instant now = Instant.parse("2026-12-01T03:10:00Z");

  @Test
  void halfOpenRangesPermitAdjacency() {
    var first = new TimeRange(now, now.plusSeconds(3600));
    var next = new TimeRange(first.end(), first.end().plusSeconds(3600));
    assertFalse(first.overlaps(next));
    assertFalse(first.includes(first.end()));
    assertTrue(first.includes(first.start()));
    assertThrows(BusinessFailure.class, () -> new TimeRange(now, now));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  void positiveCapacity(int value) {
    assertThrows(BusinessFailure.class, () -> Values.capacity(value));
  }

  @Test
  void openPolicyCannotBook() {
    assertThrows(BusinessFailure.class, () -> new AdmissionPolicy.Open().evaluate(null));
  }

  @Test
  void reservedPolicyRequiresCapacityAndNoOverlap() {
    var policy = new AdmissionPolicy.Reserved();
    policy.evaluate(
        new AdmissionPolicy.Context(
            true,
            EventStatus.ONGOING,
            SessionStatus.SCHEDULED,
            now.plusSeconds(1000),
            now.minusSeconds(5),
            now.plusSeconds(500),
            false,
            0,
            1,
            false,
            now));
    var failure =
        assertThrows(
            BusinessFailure.class,
            () ->
                policy.evaluate(
                    new AdmissionPolicy.Context(
                        true,
                        EventStatus.ONGOING,
                        SessionStatus.SCHEDULED,
                        now.plusSeconds(1000),
                        now.minusSeconds(5),
                        now.plusSeconds(500),
                        false,
                        0,
                        1,
                        true,
                        now)));
    assertEquals("PERSONAL_SCHEDULE_CONFLICT", failure.code());
  }

  @Test
  void restoreHistoricalRegistrationDoesNotCreateNewCodeOrTime() {
    var id = UUID.randomUUID();
    var record =
        new Registration(
            id, UUID.randomUUID(), UUID.randomUUID(), "old", "CANCELLED", now.minusSeconds(5), now);
    assertSame(
        record,
        record.cancel(now.minusSeconds(10), EventStatus.CANCELLED, true, now.plusSeconds(100)));
    assertEquals(id, record.id());
    assertEquals("old", record.code());
  }

  @Test
  void attendanceBounds() {
    var policy = new AttendancePolicy();
    var start = now.plusSeconds(1800);
    var end = start.plusSeconds(3600);
    policy.firstEntry(EventStatus.PUBLISHED, start, end, now);
    assertThrows(
        BusinessFailure.class,
        () -> policy.firstEntry(EventStatus.PUBLISHED, start, end, now.minusNanos(1)));
    assertThrows(
        BusinessFailure.class, () -> policy.firstEntry(EventStatus.PUBLISHED, start, end, end));
  }

  @Test
  void overdueDraftCanCancelButPublishedMustComplete() {
    var d =
        new EventDetails(
            "Event",
            "",
            "MEETING",
            "UTC",
            now.minusSeconds(60),
            now.minusSeconds(1),
            1,
            now.minusSeconds(1000),
            now.minusSeconds(500),
            now.minusSeconds(100));
    var draft = Event.draft(UUID.randomUUID(), d);
    assertTrue(draft.cancel(now));
    assertFalse(draft.cancel(now));
    var published =
        Event.restore(UUID.randomUUID(), UUID.randomUUID(), d, "PUBLISHED", now.minusSeconds(2000));
    assertThrows(BusinessFailure.class, () -> published.start(now));
    published.complete(now);
    assertEquals(EventStatus.COMPLETED, published.status());
  }
}
