package cse.oom.team14.common;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OperationalSnapshotTest {
    private static final Instant START = Instant.parse("2026-11-16T01:00:00Z");

    @TempDir
    Path directory;

    @Test
    void restoresBusinessDataAndTheMatchingNotificationsTogether() throws Exception {
        FileDataStore writer = new FileDataStore(directory);
        OperationalSnapshot saved = snapshot(1, new Member("m1", "회원", "010-1111-2222"));

        writer.saveOperationalSnapshot(saved, 0);
        OperationalSnapshot restored = new FileDataStore(directory).loadOperationalSnapshot().orElseThrow();

        assertEquals(1, restored.revision());
        assertEquals("예약", restored.seats().getFirst().getStateName());
        assertEquals("m1", restored.members().getFirst().getMemberId());
        assertEquals(Drink.LATTE, restored.orders().getFirst().getDrink());
        assertEquals(saved.reservations(), restored.reservations());
        assertEquals(saved.notifications(), restored.notifications());
        assertEquals(Set.of("cleared-1"), restored.clearedNotificationIds());
        assertEquals(Map.of(Drink.LATTE, 3), restored.stock());
    }

    @Test
    void restoresAnOlderGenerationWithoutClearedNotificationHistory() throws Exception {
        FileDataStore store = new FileDataStore(directory);
        OperationalSnapshot saved = snapshot(1, new Member("m1", "회원", "010-1111-2222"));
        store.saveOperationalSnapshot(saved, 0);
        Files.delete(directory.resolve("generation-1").resolve("cleared-notifications.dat"));

        OperationalSnapshot restored = store.loadOperationalSnapshot().orElseThrow();
        assertEquals(saved.notifications(), restored.notifications());
        assertTrue(restored.clearedNotificationIds().isEmpty());
        store.saveOperationalSnapshot(snapshot(2, restored.members().getFirst()), restored.revision());
        assertEquals(2, store.loadOperationalSnapshot().orElseThrow().revision());
    }

    @Test
    void ignoresIncompleteStagingAndReadsLegacyFilesBeforeMigration() throws Exception {
        FileDataStore store = new FileDataStore(directory);
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        store.saveSeats(List.of(seat));
        Files.createFile(directory.resolve("members.dat"));
        Path staging = Files.createDirectory(directory.resolve(".pending-abandoned"));
        Files.createFile(staging.resolve("seats.dat"));

        assertTrue(store.loadOperationalSnapshot().isEmpty());
        assertEquals(seat.getSeatKey(), store.loadSeats().getFirst().getSeatKey());
        assertTrue(store.loadMembers().isEmpty());
    }

    @Test
    void rejectsStaleWritersWithoutReplacingThePublishedData() throws Exception {
        FileDataStore first = new FileDataStore(directory);
        FileDataStore second = new FileDataStore(directory);
        first.saveOperationalSnapshot(snapshot(1, new Member("m1", "첫 번째", "010-1111-2222")), 0);

        assertThrows(IOException.class, () ->
                second.saveOperationalSnapshot(snapshot(1, new Member("m1", "두 번째", "010-1111-2222")), 0));
        assertThrows(IOException.class, () -> second.saveSeats(List.of()));
        assertEquals("첫 번째", second.loadOperationalSnapshot().orElseThrow().members().getFirst().getName());
    }

    @Test
    void leavesThePreviousSnapshotIntactIfWritingFailsAfterStagingBegins() throws Exception {
        FileDataStore first = new FileDataStore(directory);
        OperationalSnapshot previous = snapshot(1, new Member("m1", "첫 번째", "010-1111-2222"));
        first.saveOperationalSnapshot(previous, 0);

        assertThrows(IOException.class, () -> first.saveOperationalSnapshot(snapshot(2, new UnwritableMember()), 1));

        OperationalSnapshot restored = new FileDataStore(directory).loadOperationalSnapshot().orElseThrow();
        assertEquals(1, restored.revision());
        assertEquals(previous.notifications(), restored.notifications());
        try (var staged = Files.newDirectoryStream(directory, ".pending-*")) {
            assertTrue(!staged.iterator().hasNext());
        }
    }

    @Test
    void reportsDamageAndRejectsWritesInsteadOfFallingBackToOldData() throws Exception {
        FileDataStore store = new FileDataStore(directory);
        Member member = new Member("m1", "회원", "010-1111-2222");
        store.saveOperationalSnapshot(snapshot(1, member), 0);
        store.saveOperationalSnapshot(snapshot(2, member), 1);
        Files.writeString(directory.resolve("generation-2").resolve("notifications.dat"), "손상된 파일");

        assertThrows(IOException.class, store::loadOperationalSnapshot);
        assertThrows(IOException.class, () -> store.saveOperationalSnapshot(snapshot(3, member), 2));
    }

    @Test
    void reportsAnExistingFileLockAndAllowsRetryAfterRelease() throws Exception {
        FileDataStore store = new FileDataStore(directory);
        OperationalSnapshot saved = snapshot(1, new Member("m1", "회원", "010-1111-2222"));
        try (var channel = FileChannel.open(directory.resolve(".operational.lock"), CREATE, WRITE);
                var lock = channel.lock()) {
            assertThrows(IOException.class, () -> store.saveOperationalSnapshot(saved, 0));
        }
        store.saveOperationalSnapshot(saved, 0);
        assertEquals(1, store.loadOperationalSnapshot().orElseThrow().revision());
    }

    private static OperationalSnapshot snapshot(long revision, Member member) {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        seat.reserve();
        Reservation reservation = new Reservation("m1", seat.getSeatKey(),
                new TimeRange(START, START.plusSeconds(7_200)), new Charge("HOURLY", "시간제", 3_000));
        Notification notification = new Notification("confirmation-" + revision, NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("m1"), START, "예약이 완료되었습니다.");
        return new OperationalSnapshot(revision, List.of(seat), List.of(member),
                List.of(new Order(1, "m1", member.getName(), Drink.LATTE)), List.of(reservation),
                List.of(notification), Map.of(Drink.LATTE, 3), Set.of("cleared-" + revision));
    }

    private static final class UnwritableMember extends Member {
        private static final long serialVersionUID = 1L;

        private UnwritableMember() {
            super("m1", "저장 실패", "010-1111-2222");
        }

        private void writeObject(ObjectOutputStream out) throws IOException {
            throw new IOException("강제 저장 실패");
        }
    }
}
