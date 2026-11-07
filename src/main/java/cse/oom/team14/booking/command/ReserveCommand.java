package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;

public class ReserveCommand implements Command {
    private final Seat seat;
    private boolean executed;

    public ReserveCommand(Seat seat) {
        this.seat = seat;
    }

    @Override public void execute() {
        seat.reserve();
        executed = true;
    }

    @Override public void undo() {
        if (!executed) return;
        seat.changeState(new EmptyState());
        executed = false;
    }
}
