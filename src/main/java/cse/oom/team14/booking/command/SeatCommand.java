package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatState;

public abstract class SeatCommand extends StateCommand<SeatState> {
    protected final Seat seat;

    protected SeatCommand(Seat seat, String label) {
        super(label);
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
    }

    @Override protected SeatState currentState() { return seat.getState(); }
    @Override protected void restoreState(SeatState state) { seat.changeState(state); }
    @Override protected String subject() { return seat.getDisplayName(); }
}
