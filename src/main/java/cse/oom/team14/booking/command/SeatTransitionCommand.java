package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import java.util.function.Consumer;

/** 좌석의 단일 상태 전이를 Command로 캡슐화한다. */
public final class SeatTransitionCommand extends SeatCommand {
    private final Consumer<Seat> action;

    SeatTransitionCommand(Seat seat, String label, Consumer<Seat> action) {
        super(seat, label);
        if (action == null) throw new IllegalArgumentException("action must not be null");
        this.action = action;
    }

    @Override
    protected void perform() {
        action.accept(seat);
    }
}
