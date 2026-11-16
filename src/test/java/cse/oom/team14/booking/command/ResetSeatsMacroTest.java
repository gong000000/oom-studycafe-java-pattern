package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.common.command.Command;
import cse.oom.team14.common.command.CommandListener;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResetSeatsMacroTest {
    private List<Seat> busySeats() {
        Seat a = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Seat b = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        Seat c = OpenSeatFactory.INSTANCE.createSeat(3, 1, 1);
        a.reserve();
        b.reserve(); b.checkIn();
        c.reserve(); c.checkIn(); c.goOut();
        return new ArrayList<>(List.of(a, b, c));
    }

    @Test
    void resetMakesEverySeatEmptyEvenFromBusyStates() {
        List<Seat> seats = busySeats();
        SeatCommands.resetAll(seats).execute();
        for (Seat s : seats) assertSame(EmptyState.INSTANCE, s.getState());
    }

    @Test
    void undoRestoresEachSeatToItsOwnPreviousState() {
        List<Seat> seats = busySeats();
        Command reset = SeatCommands.resetAll(seats);
        reset.execute();
        reset.undo();
        assertSame(ReservedState.INSTANCE, seats.get(0).getState());
        assertSame(OccupiedState.INSTANCE, seats.get(1).getState());
        assertSame(AwayState.INSTANCE, seats.get(2).getState());
    }

    @Test
    void resetIsLoggedAndUndoableThroughCommandManager() {
        List<Seat> seats = busySeats();
        List<String> events = new ArrayList<>();
        CommandManager m = new CommandManager();
        m.addListener(new CommandListener() {
            @Override public void onExecuted(Command c) { events.add("EXECUTE " + c.getDescription()); }
            @Override public void onUndone(Command c)   { events.add("UNDO " + c.getDescription()); }
            @Override public void onRedone(Command c)   { events.add("REDO " + c.getDescription()); }
        });

        m.execute(SeatCommands.resetAll(seats));
        m.undo();
        m.redo();
        assertSame(EmptyState.INSTANCE, seats.get(1).getState());
        assertEquals(List.of("EXECUTE 좌석 전체 초기화", "UNDO 좌석 전체 초기화", "REDO 좌석 전체 초기화"), events);
        m.undo();
        assertSame(OccupiedState.INSTANCE, seats.get(1).getState());
    }

    @Test
    void undoRefusedWhenASeatChangedAfterReset() {
        List<Seat> seats = busySeats();
        Command reset = SeatCommands.resetAll(seats);
        reset.execute();
        seats.get(0).reserve();
        assertThrows(IllegalStateException.class, reset::undo);
        assertSame(ReservedState.INSTANCE, seats.get(0).getState());
        assertSame(EmptyState.INSTANCE, seats.get(1).getState());
    }

    @Test
    void laterChangesToTheOriginalListDoNotAffectTheCommand() {
        List<Seat> seats = busySeats();
        Command reset = SeatCommands.resetAll(seats);
        seats.add(OpenSeatFactory.INSTANCE.createSeat(9, 1, 1));
        reset.execute();
        assertSame(EmptyState.INSTANCE, seats.get(2).getState());
        assertEquals(4, seats.size());
    }

    @Test
    void rejectsNullList() {
        assertThrows(IllegalArgumentException.class, () -> SeatCommands.resetAll(null));
    }
}
