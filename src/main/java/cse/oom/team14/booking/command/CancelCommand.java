package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class CancelCommand extends SeatCommand {
    public CancelCommand(Seat seat) {
        super(seat, "예약취소");
    }

    @Override
    protected void doExecute() {
        seat.cancel();
    }
}
