package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class CleanCommand extends SeatCommand {
    public CleanCommand(Seat seat) {
        super(seat, "청소완료");
    }

    @Override
    protected void doExecute() {
        seat.clean();
    }
}
