package cse.oom.team14.common;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.booking.command.SeatCommands;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.PreparingState;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.ReservedState;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileDataStoreTest {
    private interface StoreTest {
        void run(FileDataStore store) throws Exception;
    }

    private void withTempStore(StoreTest test) throws Exception {
        Path dir = Files.createTempDirectory("studycafe-test");
        try {
            test.run(new FileDataStore(dir));
        } finally {
            if (Files.exists(dir)) {
                try (var paths = Files.walk(dir)) {
                    paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                }
            }
        }
    }

    @Test
    void loadReturnsEmptyListsWhenNoFilesExist() throws Exception {
        withTempStore(store -> {
            assertTrue(store.loadSeats().isEmpty());
            assertTrue(store.loadMembers().isEmpty());
            assertTrue(store.loadOrders().isEmpty());
            assertTrue(store.loadReservations().isEmpty());
            assertTrue(store.readCommandLog().isEmpty());
        });
    }

    @Test
    void loadsLegacySeatsMembersAndOrders() throws Exception {
        withTempStore(store -> {
            Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
            seat.reserve();
            Member member = new Member("m1", "홍길동", "010-1111-2222");
            Order order = new Order(1, "m1", "홍길동", Drink.LATTE);
            order.startPreparing();

            LegacyDataFiles.write(store.dataDir(), "seats.dat", List.of(seat));
            LegacyDataFiles.write(store.dataDir(), "members.dat", List.of(member));
            LegacyDataFiles.write(store.dataDir(), "orders.dat", List.of(order));

            Seat loadedSeat = store.loadSeats().get(0);
            assertSame(ReservedState.INSTANCE, loadedSeat.getState());

            Member loadedMember = store.loadMembers().get(0);
            assertEquals("m1", loadedMember.getMemberId());
            assertEquals("홍길동", loadedMember.getName());

            Order loadedOrder = store.loadOrders().get(0);
            assertEquals(1, loadedOrder.getOrderId());
            assertEquals("m1", loadedOrder.getMemberId());
            assertEquals(Drink.LATTE, loadedOrder.getDrink());
            assertSame(PreparingState.INSTANCE, loadedOrder.getState());
        });
    }

    @Test
    void appendCommandLogKeepsHistoryInOrder() throws Exception {
        withTempStore(store -> {
            store.appendCommandLog("EXECUTE | 1F A-1 — 예약");
            store.appendCommandLog("UNDO | 1F A-1 — 예약");
            List<String> lines = store.readCommandLog();
            assertEquals(2, lines.size());
            assertTrue(lines.get(0).endsWith("| EXECUTE | 1F A-1 — 예약"));
            assertTrue(lines.get(1).endsWith("| UNDO | 1F A-1 — 예약"));
        });
    }

    @Test
    void commandManagerLogsToFileThroughFileLogger() throws Exception {
        withTempStore(store -> {
            CommandManager m = new CommandManager();
            m.addListener(new CommandFileLogger(store));
            Seat seat = OpenSeatFactory.INSTANCE.createSeat(3, 1, 1);
            m.execute(SeatCommands.reserve(seat));
            m.undo();
            m.redo();
            List<String> lines = store.readCommandLog();
            assertEquals(3, lines.size());
            assertTrue(lines.get(0).endsWith("| EXECUTE | 1F A-3 — 예약"));
            assertTrue(lines.get(1).endsWith("| UNDO | 1F A-3 — 예약"));
            assertTrue(lines.get(2).endsWith("| REDO | 1F A-3 — 예약"));
        });
    }

    @Test
    void loadsLegacyReservations() throws Exception {
        withTempStore(store -> {
            assertTrue(store.loadReservations().isEmpty());
            Instant start = Instant.parse("2026-11-10T01:00:00Z");
            Reservation saved = new Reservation("m1", "1F/A/1",
                    new TimeRange(start, start.plusSeconds(7200)), new Charge("HOURLY", "시간제", 3_000));

            LegacyDataFiles.write(store.dataDir(), "reservations.dat", List.of(saved));

            assertEquals(List.of(saved), store.loadReservations());
        });
    }
}
