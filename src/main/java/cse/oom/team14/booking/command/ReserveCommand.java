package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;

public class ReserveCommand extends SeatCommand {
    public ReserveCommand(Seat seat) {
        super(seat, "예약");
    }

    @Override
    protected void doExecute() {
        seat.reserve();
    }
}
