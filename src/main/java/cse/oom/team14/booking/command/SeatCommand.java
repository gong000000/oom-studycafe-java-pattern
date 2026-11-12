package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public abstract class SeatCommand extends StateCommand<Seat.Snapshot> {
    protected final Seat seat;

    protected SeatCommand(Seat seat, String label) {
        super(label);
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
    }

    @Override protected Seat.Snapshot currentState() { return seat.snapshot(); }
    @Override protected void restoreState(Seat.Snapshot snapshot) { seat.restore(snapshot); }
    @Override protected String subject() { return seat.getDisplayName(); }
}
