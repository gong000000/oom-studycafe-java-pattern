package cse.oom.team14.common;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.common.CommandLogStore;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.booking.command.SeatCommands;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.common.OperationalSnapshot;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CommandFileLoggerTest {

    private static final class InMemoryStore implements DataStore {
        final List<String> lines = new ArrayList<>();
        boolean failOnAppend;

        @Override public void appendCommandLog(String line) throws IOException {
            if (failOnAppend) throw new IOException("disk full");
            lines.add(line);
        }
        @Override public List<String> readCommandLog() { return lines; }
        @Override public void saveSeats(List<Seat> seats) { }
        @Override public List<Seat> loadSeats() { return new ArrayList<>(); }
        @Override public void saveMembers(List<Member> members) { }
        @Override public List<Member> loadMembers() { return new ArrayList<>(); }
        @Override public void saveOrders(List<Order> orders) { }
        @Override public List<Order> loadOrders() { return new ArrayList<>(); }
        @Override public void saveReservations(List<Reservation> reservations) { }
        @Override public List<Reservation> loadReservations() { return new ArrayList<>(); }
        @Override public java.util.Optional<OperationalSnapshot> loadOperationalSnapshot() { return java.util.Optional.empty(); }
        @Override public void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) { }
    }

    @Test
    void writesOneLinePerEventInStableFormat() {
        InMemoryStore store = new InMemoryStore();
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.addListener(new CommandFileLogger(store));

        m.execute(SeatCommands.reserve(seat));
        m.undo();
        m.redo();
        assertThrows(IllegalStateException.class, () -> m.execute(SeatCommands.reserve(seat)));

        assertEquals(4, store.lines.size());
        assertEquals("EXECUTE | 1F A-1 — 예약", store.lines.get(0));
        assertEquals("UNDO | 1F A-1 — 예약", store.lines.get(1));
        assertEquals("REDO | 1F A-1 — 예약", store.lines.get(2));
        assertTrue(store.lines.get(3).startsWith("EXECUTE FAILED | 1F A-1 — 예약 | "));
    }

    @Test
    void storageFailureDoesNotBreakTheCommand() {
        InMemoryStore store = new InMemoryStore();
        store.failOnAppend = true;
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.addListener(new CommandFileLogger(store));

        m.execute(SeatCommands.reserve(seat));
        assertEquals("예약", seat.getStateName());
        assertTrue(store.lines.isEmpty());
    }

    @Test
    void worksWithAnyMinimalCommandLogStore() {
        List<String> lines = new ArrayList<>();
        CommandLogStore minimal = new CommandLogStore() {
            @Override public void appendCommandLog(String line) { lines.add(line); }
            @Override public List<String> readCommandLog() { return lines; }
        };
        CommandManager m = new CommandManager();
        m.addListener(new CommandFileLogger(minimal));

        m.execute(SeatCommands.reserve(OpenSeatFactory.INSTANCE.createSeat(1, 1, 1)));

        assertEquals(List.of("EXECUTE | 1F A-1 — 예약"), lines);
    }

    @Test
    void rejectsNullStore() {
        assertThrows(IllegalArgumentException.class, () -> new CommandFileLogger(null));
    }
}
