package cse.oom.team14.booking.command;

import cse.oom.team14.common.command.Command;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.CleaningState;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeatCommandTest {
    private Seat seatIn(Class<?> stateType) {
        Seat seat = new Seat(1, 1, 1);
        if (stateType == EmptyState.class) return seat;
        seat.reserve();
        if (stateType == ReservedState.class) return seat;
        seat.checkIn();
        if (stateType == OccupiedState.class) return seat;
        if (stateType == AwayState.class) { seat.goOut(); return seat; }
        if (stateType == CleaningState.class) { seat.checkOut(); return seat; }
        throw new IllegalArgumentException();
    }

    private void assertRoundTrip(Command command, Seat seat, Class<?> before, Class<?> after) {
        command.execute();
        assertEquals(after, seat.getState().getClass());
        command.undo();
        assertEquals(before, seat.getState().getClass());
    }

    @Test
    void reserveExecuteAndUndo() {
        Seat s = seatIn(EmptyState.class);
        assertRoundTrip(new ReserveCommand(s), s, EmptyState.class, ReservedState.class);
    }

    @Test
    void cancelExecuteAndUndo() {
        Seat s = seatIn(ReservedState.class);
        assertRoundTrip(new CancelCommand(s), s, ReservedState.class, EmptyState.class);
    }

    @Test
    void checkInExecuteAndUndo() {
        Seat s = seatIn(ReservedState.class);
        assertRoundTrip(new CheckInCommand(s), s, ReservedState.class, OccupiedState.class);
    }

    @Test
    void goOutExecuteAndUndo() {
        Seat s = seatIn(OccupiedState.class);
        assertRoundTrip(new GoOutCommand(s), s, OccupiedState.class, AwayState.class);
    }

    @Test
    void backExecuteAndUndo() {
        Seat s = seatIn(AwayState.class);
        assertRoundTrip(new BackCommand(s), s, AwayState.class, OccupiedState.class);
    }

    @Test
    void checkOutExecuteAndUndo() {
        Seat s = seatIn(OccupiedState.class);
        assertRoundTrip(new CheckOutCommand(s), s, OccupiedState.class, CleaningState.class);
    }

    @Test
    void cleanExecuteAndUndo() {
        Seat s = seatIn(CleaningState.class);
        assertRoundTrip(new CleanCommand(s), s, CleaningState.class, EmptyState.class);
    }

    @Test
    void undoMustNotOverwriteStateChangedAfterwards() {
        Seat seat = new Seat(1, 1, 1);
        Command reserve = new ReserveCommand(seat);
        reserve.execute();
        seat.checkIn();

        assertThrows(IllegalStateException.class, reserve::undo);
        assertTrue(seat.getState() instanceof OccupiedState);
    }

    @Test
    void failedExecuteLeavesNoTraceAndCannotBeUndone() {
        Seat seat = new Seat(1, 1, 1);
        Command checkIn = new CheckInCommand(seat);
        assertThrows(IllegalStateException.class, checkIn::execute);
        assertTrue(seat.getState() instanceof EmptyState);
        assertThrows(IllegalStateException.class, checkIn::undo);
    }

    @Test
    void cannotExecuteTwiceOrUndoTwice() {
        Seat seat = new Seat(1, 1, 1);
        Command reserve = new ReserveCommand(seat);
        reserve.execute();
        assertThrows(IllegalStateException.class, reserve::execute);
        reserve.undo();
        assertThrows(IllegalStateException.class, reserve::undo);
        reserve.execute();
        assertTrue(seat.getState() instanceof ReservedState);
    }

    @Test
    void descriptionContainsSeatAndAction() {
        Seat seat = new Seat(3, 1, 1);
        assertEquals("1F A-3 — 예약", new ReserveCommand(seat).getDescription());
        assertEquals("1F A-3 — 예약취소", new CancelCommand(seat).getDescription());
    }

    @Test
    void nullSeatRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ReserveCommand(null));
    }
}
