package cse.oom.team14.pass;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PeriodPassBookTest {
    private static final Instant NOW = Instant.parse("2026-11-22T01:00:00Z");

    @Test
    void registersFindsAndFiltersPasses() {
        PeriodPassBook book = new PeriodPassBook();
        PeriodPass pass = pass("pass-1", 4, NOW);
        book.add(pass);

        assertSame(pass, book.require("pass-1"));
        assertEquals(List.of(pass), book.activePasses("m1", NOW));
        assertTrue(book.activePasses("m1", NOW.plus(29, ChronoUnit.DAYS)).isEmpty());
        assertThrows(IllegalStateException.class, () -> book.add(pass));
    }

    @Test
    void useDeductsOneUseAndRestoreReturnsIt() {
        PeriodPassBook book = new PeriodPassBook();
        book.add(pass("pass-1", 4, NOW));

        PassUsage usage = book.use("pass-1", "reservation-1", NOW.plus(1, ChronoUnit.HOURS));

        assertEquals(27, book.require("pass-1").remainingUses());
        assertSame(usage, book.usageFor("reservation-1").orElseThrow());
        assertThrows(IllegalStateException.class,
                () -> book.use("pass-1", "reservation-1", NOW.plus(2, ChronoUnit.HOURS)));

        assertSame(usage, book.restore("reservation-1").orElseThrow());
        assertEquals(28, book.require("pass-1").remainingUses());
        assertTrue(book.usageFor("reservation-1").isEmpty());
        book.reapply(usage);
        assertEquals(27, book.require("pass-1").remainingUses());
    }

    @Test
    void restoreAllRestoresEveryUsage() {
        PeriodPassBook book = new PeriodPassBook();
        book.add(pass("pass-1", 4, NOW));
        book.use("pass-1", "reservation-1", NOW);
        book.use("pass-1", "reservation-2", NOW);

        List<PassUsage> restored = book.restoreAll();

        assertEquals(2, restored.size());
        assertEquals(28, book.require("pass-1").remainingUses());
        assertTrue(book.usages().isEmpty());
        book.reapplyAll(restored);
        assertEquals(26, book.require("pass-1").remainingUses());
    }

    @Test
    void usedPassCannotBeRemovedAndRequiresMatchingPeriod() {
        PeriodPassBook book = new PeriodPassBook();
        PeriodPass pass = pass("pass-1", 4, NOW);
        book.add(pass);
        book.use("pass-1", "reservation-1", NOW);

        assertThrows(IllegalStateException.class, () -> book.remove(pass));
        assertThrows(IllegalStateException.class,
                () -> book.requireActive("m1", 4, NOW, new cse.oom.team14.pricing.TimeRange(
                        NOW.plus(30, ChronoUnit.DAYS), NOW.plus(31, ChronoUnit.DAYS))));
    }

    private static PeriodPass pass(String id, int weeks, Instant now) {
        return new PeriodPass(id, "m1", weeks, now, now, now.plus(weeks * 7L, ChronoUnit.DAYS),
                120_000, "pay-" + id, weeks * 7, weeks * 7);
    }
}
