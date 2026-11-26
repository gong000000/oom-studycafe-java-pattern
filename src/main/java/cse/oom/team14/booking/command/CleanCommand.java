package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import java.util.UUID;

/** 청소 완료와 준비 키 기록을 하나의 Command로 처리한다. */
public final class CleanCommand extends SeatCommand {
    private final String readyKey = UUID.randomUUID().toString();

    public CleanCommand(Seat seat) {
        super(seat, "청소완료");
    }

    @Override
    protected void perform() {
        seat.clean(readyKey);
    }
}
