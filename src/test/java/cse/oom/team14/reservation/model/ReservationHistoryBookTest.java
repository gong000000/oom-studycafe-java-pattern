package cse.oom.team14.reservation.model;

import cse.oom.team14.pricing.TimeRange;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReservationHistoryBookTest {
    private static final Instant NOW = Instant.parse("2026-11-22T01:00:00Z");

    @Test
    void recordsFiltersAndRemovesHistory() {
        ReservationHistoryBook book = new ReservationHistoryBook();
        ReservationHistoryEntry first = entry("h1", "m1", ReservationAction.RESERVED, NOW);
        ReservationHistoryEntry second = entry("h2", "m2", ReservationAction.CANCELED, NOW.plusSeconds(60));
        book.add(first);
        book.add(second);

        assertEquals(1, book.forMember("m1").size());
        assertEquals(2, book.all().size());
        assertThrows(IllegalStateException.class, () -> book.add(first));
        book.remove(first);
        assertEquals(1, book.all().size());
    }

    private static ReservationHistoryEntry entry(String id, String memberId, ReservationAction action, Instant at) {
        return new ReservationHistoryEntry(id, memberId, "1F/A/1",
                new TimeRange(at.plusSeconds(3600), at.plusSeconds(7200)), 3_000, "시간제", action, at, "r-" + id);
    }
}
