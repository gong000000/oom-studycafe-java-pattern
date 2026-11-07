package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class GoOutCommand extends SeatCommand {
    public GoOutCommand(Seat seat) {
        super(seat, "외출");
    }

    @Override
    protected void doExecute() {
        seat.goOut();
    }
}
