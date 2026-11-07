package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class CheckInCommand extends SeatCommand {
    public CheckInCommand(Seat seat) {
        super(seat, "입실");
    }

    @Override
    protected void doExecute() {
        seat.checkIn();
    }
}
