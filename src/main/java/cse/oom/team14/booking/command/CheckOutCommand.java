package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class CheckOutCommand extends SeatCommand {
    public CheckOutCommand(Seat seat) {
        super(seat, "퇴실");
    }

    @Override
    protected void doExecute() {
        seat.checkOut();
    }
}
