package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class BackCommand extends SeatCommand {
    public BackCommand(Seat seat) {
        super(seat, "복귀");
    }

    @Override
    protected void doExecute() {
        seat.back();
    }
}
