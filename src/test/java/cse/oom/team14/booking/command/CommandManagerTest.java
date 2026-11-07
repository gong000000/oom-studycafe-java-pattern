package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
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
}
