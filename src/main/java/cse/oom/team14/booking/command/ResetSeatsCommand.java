package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatState;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ResetSeatsCommand extends AbstractCommand {
    private final List<Seat> seats;
    private final Map<Seat, SeatState> before = new LinkedHashMap<>();

    public ResetSeatsCommand(List<Seat> seats) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        this.seats = List.copyOf(seats);
    }

    @Override
    protected void doExecute() {
        before.clear();
        for (Seat seat : seats) {
            before.put(seat, seat.getState());
            seat.reset();
        }
    }

    @Override
    protected void doUndo() {
        for (Seat seat : seats) {
            if (seat.getState() != EmptyState.INSTANCE) {
                throw new IllegalStateException("이후 좌석 상태가 바뀌어 되돌릴 수 없습니다.");
            }
        }
        before.forEach(Seat::restore);
    }

    @Override
    public String getDescription() {
        return "좌석 전체 초기화";
    }
}
