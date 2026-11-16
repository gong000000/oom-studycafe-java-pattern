package cse.oom.team14.booking.command;

import cse.oom.team14.common.command.SnapshotCommand;
import cse.oom.team14.seat.model.Seat;

public abstract class SeatCommand extends SnapshotCommand<Seat.BookingSnapshot> {
    protected final Seat seat;

    protected SeatCommand(Seat seat, String label) {
        super(label);
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
    }

    @Override protected Seat.BookingSnapshot currentState() { return seat.bookingSnapshot(); }
    @Override protected void restoreState(Seat.BookingSnapshot snapshot) { seat.restoreBookingSnapshot(snapshot); }
    @Override protected String subject() { return seat.getDisplayName(); }
}
