package cse.oom.team14.booking.command;

import cse.oom.team14.common.command.SnapshotCommand;
import cse.oom.team14.common.state.StateSnapshot;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.model.Seat;

public abstract class SeatCommand extends SnapshotCommand<StateSnapshot<SeatState>> {
    protected final Seat seat;

    protected SeatCommand(Seat seat, String label) {
        super(label);
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
    }

    @Override protected StateSnapshot<SeatState> currentState() { return seat.snapshot(); }
    @Override protected void restoreState(StateSnapshot<SeatState> snapshot) { seat.restore(snapshot); }
    @Override protected String subject() { return seat.getDisplayName(); }
}
