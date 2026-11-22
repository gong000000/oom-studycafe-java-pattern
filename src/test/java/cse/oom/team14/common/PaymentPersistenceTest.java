package cse.oom.team14.common;

import cse.oom.team14.pass.PassUsage;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.Refund;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PaymentPersistenceTest {
    @TempDir
    Path directory;

    @Test
    void paymentsAndRefundsSurviveSnapshotRoundTrip() throws Exception {
        Instant paidAt = Instant.parse("2026-11-22T01:00:00Z");
        Payment payment = new Payment("p1", "m1", 10_000, PaymentMethod.POINT, paidAt,
                "좌석·음료", List.of("r1"), List.of(1));
        Refund refund = new Refund("f1", "p1", 2_000, paidAt.plusSeconds(60), "부분 환불");
        OperationalSnapshot snapshot = new OperationalSnapshot(1, List.of(), List.of(), List.of(), List.of(),
                List.of(), Map.of(), Set.of(), List.of(payment), List.of(refund));
        FileDataStore store = new FileDataStore(directory);

        store.saveOperationalSnapshot(snapshot, 0);
        OperationalSnapshot restored = store.loadOperationalSnapshot().orElseThrow();

        assertEquals(List.of(payment), restored.payments());
        assertEquals(List.of(refund), restored.refunds());
    }

    @Test
    void periodPassesAndUsagesSurviveSnapshotRoundTrip() throws Exception {
        Instant now = Instant.parse("2026-11-22T01:00:00Z");
        PeriodPass pass = new PeriodPass("pass-1", "m1", 4, now, now,
                now.plus(28, ChronoUnit.DAYS), 120_000, "p1", 28, 27);
        PassUsage usage = new PassUsage("usage-1", "pass-1", "r1", now.plusSeconds(60));
        OperationalSnapshot snapshot = new OperationalSnapshot(1, List.of(), List.of(), List.of(), List.of(),
                List.of(), Map.of(), Set.of(), List.of(), List.of(), List.of(pass), List.of(usage));
        FileDataStore store = new FileDataStore(directory);

        store.saveOperationalSnapshot(snapshot, 0);
        OperationalSnapshot restored = store.loadOperationalSnapshot().orElseThrow();

        assertEquals(List.of(pass), restored.periodPasses());
        assertEquals(List.of(usage), restored.passUsages());
    }
}
