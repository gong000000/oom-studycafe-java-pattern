package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.ReservedState;

public class CancelCommand implements Command {
    private final Seat seat;
    private boolean executed;

    public CancelCommand(Seat seat) {
        this.seat = seat;
    }

    @Override public void execute() {
        seat.cancel();
        executed = true;
    }

    @Override public void undo() {
        if (!executed) return;
        seat.changeState(new ReservedState());
        executed = false;
    }
}
