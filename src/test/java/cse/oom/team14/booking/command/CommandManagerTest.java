package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CommandManagerTest {
    @Test
    void undoWalksBackWholeLifecycleInLifoOrder() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.execute(new CheckInCommand(seat));
        m.execute(new GoOutCommand(seat));
        m.execute(new BackCommand(seat));
        m.execute(new CheckOutCommand(seat));
        m.execute(new CleanCommand(seat));
        assertEquals(6, m.size());
        assertTrue(seat.getState() instanceof EmptyState);

        m.undo();
        assertEquals("퇴실정리중", seat.getStateName());
        m.undo();
        assertTrue(seat.getState() instanceof OccupiedState);
        m.undo();
        m.undo();
        assertTrue(seat.getState() instanceof OccupiedState);
        m.undo();
        assertTrue(seat.getState() instanceof ReservedState);
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
        assertFalse(m.canUndo());
    }

    @Test
    void failedCommandIsNotRecorded() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        assertThrows(IllegalStateException.class, () -> m.execute(new CheckInCommand(seat)));
        assertEquals(0, m.size());
        assertFalse(m.canUndo());
    }

    @Test
    void undoOnEmptyHistoryThrows() {
        assertThrows(IllegalStateException.class, () -> new CommandManager().undo());
    }

    @Test
    void undoReturnsTheUndoneCommand() {
        Seat seat = new Seat(2, 1, 1);
        CommandManager m = new CommandManager();
        Command reserve = new ReserveCommand(seat);
        m.execute(reserve);
        assertSame(reserve, m.undo());
    }

    @Test
    void undoWorksAcrossDifferentSeats() {
        Seat a = new Seat(1, 1, 1), b = new Seat(7, 1, 2);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(a));
        m.execute(new ReserveCommand(b));
        m.undo();
        assertTrue(b.isVacant());
        assertFalse(a.isVacant());
    }

    @Test
    void divergedCommandIsDroppedWhenUndoFails() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        seat.checkIn();
        assertThrows(IllegalStateException.class, m::undo);
        assertEquals(0, m.size());
        assertTrue(seat.getState() instanceof OccupiedState);
    }

    @Test
    void clearEmptiesHistory() {
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(new Seat(1, 1, 1)));
        m.clear();
        assertFalse(m.canUndo());
    }

    @Test
    void nullCommandRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CommandManager().execute(null));
    }

    @Test
    void redoReappliesUndoneCommand() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.execute(new CheckInCommand(seat));

        m.undo();
        assertTrue(seat.getState() instanceof ReservedState);
        assertTrue(m.canRedo());

        Command redone = m.redo();
        assertTrue(seat.getState() instanceof OccupiedState);
        assertEquals("1F A-1 — 입실", redone.getDescription());
        assertFalse(m.canRedo());
        assertEquals(2, m.size());
        m.undo();
        assertTrue(seat.getState() instanceof ReservedState);
    }

    @Test
    void redoWalksForwardInReverseOfUndoOrder() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.execute(new CheckInCommand(seat));
        m.execute(new GoOutCommand(seat));
        m.undo();
        m.undo();
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
        m.redo();
        assertTrue(seat.getState() instanceof ReservedState);
        m.redo();
        assertTrue(seat.getState() instanceof OccupiedState);
        m.redo();
        assertEquals("외출", seat.getStateName());
    }

    @Test
    void newCommandClearsRedoHistory() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.undo();
        assertTrue(m.canRedo());
        m.execute(new ReserveCommand(seat));
        assertFalse(m.canRedo());
        assertThrows(IllegalStateException.class, m::redo);
    }

    @Test
    void redoOnEmptyHistoryThrows() {
        assertThrows(IllegalStateException.class, () -> new CommandManager().redo());
    }

    @Test
    void failedRedoIsDropped() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.undo();
        seat.reserve();
        assertThrows(IllegalStateException.class, m::redo);
        assertFalse(m.canRedo());
        assertEquals(0, m.size());
    }

    @Test
    void clearEmptiesBothStacks() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(new ReserveCommand(seat));
        m.execute(new CheckInCommand(seat));
        m.undo();
        m.clear();
        assertFalse(m.canUndo());
        assertFalse(m.canRedo());
    }

    @Test
    void logSinkReceivesExecuteUndoRedoAndFailures() {
        List<String> log = new ArrayList<>();
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager(log::add);

        m.execute(new ReserveCommand(seat));
        m.undo();
        m.redo();
        assertThrows(IllegalStateException.class, () -> m.execute(new ReserveCommand(seat)));

        assertEquals(4, log.size());
        assertEquals("EXECUTE | 1F A-1 — 예약", log.get(0));
        assertEquals("UNDO | 1F A-1 — 예약", log.get(1));
        assertEquals("REDO | 1F A-1 — 예약", log.get(2));
        assertTrue(log.get(3).startsWith("EXECUTE FAILED | 1F A-1 — 예약 | "));
    }

    @Test
    void failingLogSinkDoesNotBreakCommands() {
        Seat seat = new Seat(1, 1, 1);
        CommandManager m = new CommandManager(line -> { throw new IllegalArgumentException("disk full"); });
        m.execute(new ReserveCommand(seat));
        assertTrue(seat.getState() instanceof ReservedState);
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
    }

    @Test
    void seatAndOrderCommandsShareOneHistory() {
        Seat seat = new Seat(1, 1, 1);
        cse.oom.team14.order.model.OrderBook book = new cse.oom.team14.order.model.OrderBook();
        cse.oom.team14.order.model.Order order = book.createOrder(
                new cse.oom.team14.seat.model.Member("m1", "홍길동", "010"),
                cse.oom.team14.order.model.Drink.LATTE);
        CommandManager m = new CommandManager();

        m.execute(new ReserveCommand(seat));
        m.execute(new PlaceOrderCommand(book, order));
        m.execute(new StartPreparingCommand(order));
        assertEquals("제조중", order.getStateName());

        m.undo();
        m.undo();
        assertEquals(0, book.size());
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
    }
}
