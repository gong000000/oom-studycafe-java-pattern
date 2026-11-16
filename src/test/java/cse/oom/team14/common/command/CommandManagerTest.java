package cse.oom.team14.common.command;

import cse.oom.team14.booking.command.SeatCommands;
import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.booking.command.*;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.command.*;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.OrderBook;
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
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.execute(SeatCommands.checkIn(seat));
        m.execute(SeatCommands.goOut(seat));
        m.execute(SeatCommands.back(seat));
        m.execute(SeatCommands.checkOut(seat));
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
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        assertThrows(IllegalStateException.class, () -> m.execute(SeatCommands.checkIn(seat)));
        assertEquals(0, m.size());
        assertFalse(m.canUndo());
    }

    @Test
    void undoOnEmptyHistoryThrows() {
        assertThrows(IllegalStateException.class, () -> new CommandManager().undo());
    }

    @Test
    void undoReturnsTheUndoneCommand() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        CommandManager m = new CommandManager();
        Command reserve = SeatCommands.reserve(seat);
        m.execute(reserve);
        assertSame(reserve, m.undo());
    }

    @Test
    void undoWorksAcrossDifferentSeats() {
        Seat a = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1), b = OpenSeatFactory.INSTANCE.createSeat(7, 1, 2);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(a));
        m.execute(SeatCommands.reserve(b));
        m.undo();
        assertSame(EmptyState.INSTANCE, b.getState());
        assertNotSame(EmptyState.INSTANCE, a.getState());
    }

    @Test
    void divergedCommandIsDroppedWhenUndoFails() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        seat.checkIn();
        assertThrows(IllegalStateException.class, m::undo);
        assertEquals(0, m.size());
        assertTrue(seat.getState() instanceof OccupiedState);
    }

    @Test
    void nullCommandRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CommandManager().execute(null));
    }

    @Test
    void redoReappliesUndoneCommand() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.execute(SeatCommands.checkIn(seat));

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
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.execute(SeatCommands.checkIn(seat));
        m.execute(SeatCommands.goOut(seat));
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
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.undo();
        assertTrue(m.canRedo());
        m.execute(SeatCommands.reserve(seat));
        assertFalse(m.canRedo());
        assertThrows(IllegalStateException.class, m::redo);
    }

    @Test
    void redoOnEmptyHistoryThrows() {
        assertThrows(IllegalStateException.class, () -> new CommandManager().redo());
    }

    @Test
    void failedRedoIsDropped() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.undo();
        seat.reserve();
        assertThrows(IllegalStateException.class, m::redo);
        assertFalse(m.canRedo());
        assertEquals(0, m.size());
    }

    @Test
    void clearEmptiesBothStacks() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.execute(SeatCommands.reserve(seat));
        m.execute(SeatCommands.checkIn(seat));
        m.undo();
        m.clear();
        assertFalse(m.canUndo());
        assertFalse(m.canRedo());
    }

    @Test
    void listenersReceiveExecuteUndoRedoAndFailureEvents() {
        List<String> events = new ArrayList<>();
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.addListener(new CommandListener() {
            @Override public void onExecuted(Command c) { events.add("EXECUTED " + c.getDescription()); }
            @Override public void onUndone(Command c)   { events.add("UNDONE " + c.getDescription()); }
            @Override public void onRedone(Command c)   { events.add("REDONE " + c.getDescription()); }
            @Override public void onFailed(CommandAction action, Command c, RuntimeException cause) {
                events.add("FAILED " + action + " " + c.getDescription());
            }
        });

        m.execute(SeatCommands.reserve(seat));
        m.undo();
        m.redo();
        assertThrows(IllegalStateException.class, () -> m.execute(SeatCommands.reserve(seat)));

        assertEquals(List.of(
                "EXECUTED 1F A-1 — 예약",
                "UNDONE 1F A-1 — 예약",
                "REDONE 1F A-1 — 예약",
                "FAILED EXECUTE 1F A-1 — 예약"), events);
    }

    @Test
    void failedUndoAndRedoAreReported() {
        List<String> failures = new ArrayList<>();
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.addListener(new CommandListener() {
            @Override public void onFailed(CommandAction action, Command c, RuntimeException cause) { failures.add(action.name()); }
        });

        m.execute(SeatCommands.reserve(seat));
        seat.checkIn();
        assertThrows(IllegalStateException.class, m::undo);

        Seat other = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        m.execute(SeatCommands.reserve(other));
        m.undo();
        other.reserve();
        assertThrows(IllegalStateException.class, m::redo);

        assertEquals(List.of("UNDO", "REDO"), failures);
    }

    @Test
    void failingListenerDoesNotBreakCommandsOrOtherListeners() {
        int[] notified = {0};
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        CommandManager m = new CommandManager();
        m.addListener(new CommandListener() {
            @Override public void onExecuted(Command c) { throw new IllegalArgumentException("disk full"); }
            @Override public void onUndone(Command c)   { throw new IllegalArgumentException("disk full"); }
        });
        m.addListener(new CommandListener() {
            @Override public void onExecuted(Command c) { notified[0]++; }
            @Override public void onUndone(Command c)   { notified[0]++; }
        });

        m.execute(SeatCommands.reserve(seat));
        assertTrue(seat.getState() instanceof ReservedState);
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
        assertEquals(2, notified[0]);
    }

    @Test
    void listenersAreNotifiedInRegistrationOrder() {
        List<String> order = new ArrayList<>();
        CommandManager m = new CommandManager();
        m.addListener(new CommandListener() { @Override public void onExecuted(Command c) { order.add("first"); } });
        m.addListener(new CommandListener() { @Override public void onExecuted(Command c) { order.add("second"); } });
        m.execute(SeatCommands.reserve(OpenSeatFactory.INSTANCE.createSeat(1, 1, 1)));
        assertEquals(List.of("first", "second"), order);
    }

    @Test
    void removedListenerStopsReceivingEvents() {
        int[] count = {0};
        CommandListener listener = new CommandListener() {
            @Override public void onExecuted(Command c) { count[0]++; }
        };
        CommandManager m = new CommandManager();
        m.addListener(listener);
        m.execute(SeatCommands.reserve(OpenSeatFactory.INSTANCE.createSeat(1, 1, 1)));
        m.removeListener(listener);
        m.execute(SeatCommands.reserve(OpenSeatFactory.INSTANCE.createSeat(2, 1, 1)));

        assertEquals(1, count[0]);
        assertThrows(IllegalArgumentException.class, () -> m.removeListener(null));
    }

    @Test
    void addListenerRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new CommandManager().addListener(null));
    }

    @Test
    void seatAndOrderCommandsShareOneHistory() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        OrderBook book = new OrderBook();
        Member member = new Member("m1", "홍길동", "010");
        CommandManager m = new CommandManager();

        m.execute(SeatCommands.reserve(seat));
        m.execute(new PlaceOrderCommand(book, new Inventory(java.util.Map.of(Drink.LATTE, 100)), member, Drink.LATTE));
        Order order = book.getOrders().get(0);
        m.execute(OrderCommands.startPreparing(order));
        assertEquals("제조중", order.getStateName());

        m.undo();
        m.undo();
        assertEquals(0, book.size());
        m.undo();
        assertTrue(seat.getState() instanceof EmptyState);
    }
}
