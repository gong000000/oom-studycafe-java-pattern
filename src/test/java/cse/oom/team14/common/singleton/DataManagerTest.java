package cse.oom.team14.common.singleton;

import cse.oom.team14.booking.command.CommandFileLogger;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.PreparingState;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.ReservedState;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DataManagerTest {
    @Test
    void testGetInstanceSame() {
        DataManager a = DataManager.getInstance();
        DataManager b = DataManager.getInstance();
        assertSame(a, b);
    }

    @Test
    void testDataManagerIsADataStore() {
        assertTrue(DataManager.getInstance() instanceof DataStore);
    }

    @Test
    void testGetInstanceSameAcrossThreads() throws Exception {
        int n = 32;
        DataManager[] results = new DataManager[n];
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> results[idx] = DataManager.getInstance());
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        for (DataManager r : results) assertSame(results[0], r);
    }

    @Test
    void testConstructorIsPrivate() throws Exception {
        var ctor = DataManager.class.getDeclaredConstructors()[0];
        assertTrue(java.lang.reflect.Modifier.isPrivate(ctor.getModifiers()));
    }

    private interface DirTest { void run(DataManager dm) throws Exception; }

    private void withTempDataDir(DirTest test) throws Exception {
        Path dir = Files.createTempDirectory("studycafe-test");
        String old = System.getProperty(DataManager.DATA_DIR_PROPERTY);
        System.setProperty(DataManager.DATA_DIR_PROPERTY, dir.toString());
        try {
            test.run(DataManager.getInstance());
        } finally {
            if (old == null) System.clearProperty(DataManager.DATA_DIR_PROPERTY);
            else System.setProperty(DataManager.DATA_DIR_PROPERTY, old);
            File[] files = dir.toFile().listFiles();
            if (files != null) for (File f : files) f.delete();
            dir.toFile().delete();
        }
    }

    @Test
    void loadReturnsEmptyListsWhenNoFilesExist() throws Exception {
        withTempDataDir(dm -> {
            assertTrue(dm.loadSeats().isEmpty());
            assertTrue(dm.loadMembers().isEmpty());
            assertTrue(dm.loadOrders().isEmpty());
            assertTrue(dm.readCommandLog().isEmpty());
        });
    }

    @Test
    void savesAndLoadsSeatsMembersAndOrders() throws Exception {
        withTempDataDir(dm -> {
            Seat seat = new Seat(1, 1, 1);
            seat.reserve();
            Member member = new Member("m1", "홍길동", "010-1111-2222");
            Order order = new Order(1, "m1", "홍길동", Drink.LATTE);
            order.startPreparing();

            dm.saveSeats(List.of(seat));
            dm.saveMembers(List.of(member));
            dm.saveOrders(List.of(order));

            Seat loadedSeat = dm.loadSeats().get(0);
            assertSame(ReservedState.INSTANCE, loadedSeat.getState());

            Member loadedMember = dm.loadMembers().get(0);
            assertEquals("m1", loadedMember.getMemberId());
            assertEquals("홍길동", loadedMember.getName());

            Order loadedOrder = dm.loadOrders().get(0);
            assertEquals(1, loadedOrder.getOrderId());
            assertEquals("m1", loadedOrder.getMemberId());
            assertEquals(Drink.LATTE, loadedOrder.getDrink());
            assertSame(PreparingState.INSTANCE, loadedOrder.getState());
        });
    }

    @Test
    void appendCommandLogKeepsHistoryInOrder() throws Exception {
        withTempDataDir(dm -> {
            dm.appendCommandLog("EXECUTE | 1F A-1 — 예약");
            dm.appendCommandLog("UNDO | 1F A-1 — 예약");
            List<String> lines = dm.readCommandLog();
            assertEquals(2, lines.size());
            assertTrue(lines.get(0).endsWith("| EXECUTE | 1F A-1 — 예약"));
            assertTrue(lines.get(1).endsWith("| UNDO | 1F A-1 — 예약"));
        });
    }

    @Test
    void commandManagerLogsToFileThroughFileLogger() throws Exception {
        withTempDataDir(dm -> {
            CommandManager m = new CommandManager();
            m.addListener(new CommandFileLogger(dm));
            Seat seat = new Seat(3, 1, 1);
            m.execute(new ReserveCommand(seat));
            m.undo();
            m.redo();
            List<String> lines = dm.readCommandLog();
            assertEquals(3, lines.size());
            assertTrue(lines.get(0).endsWith("| EXECUTE | 1F A-3 — 예약"));
            assertTrue(lines.get(1).endsWith("| UNDO | 1F A-3 — 예약"));
            assertTrue(lines.get(2).endsWith("| REDO | 1F A-3 — 예약"));
        });
    }

    @Test
    void testReservationsRoundTrip() throws Exception {
        withTempDataDir(dm -> {
            assertTrue(dm.loadReservations().isEmpty());
            java.time.Instant start = java.time.Instant.parse("2026-11-10T01:00:00Z");
            var saved = new cse.oom.team14.reservation.model.Reservation("m1", "1F/A/1",
                    new cse.oom.team14.pricing.TimeRange(start, start.plusSeconds(7200)), new cse.oom.team14.pricing.Charge("HOURLY", "시간제", 3_000));

            dm.saveReservations(List.of(saved));

            assertEquals(List.of(saved), dm.loadReservations());
        });
    }
}
