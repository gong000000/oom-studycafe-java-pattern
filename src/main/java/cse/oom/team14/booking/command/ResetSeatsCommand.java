package cse.oom.team14.booking.command;

import cse.oom.team14.common.command.AbstractCommand;
import cse.oom.team14.seat.model.Seat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ResetSeatsCommand extends AbstractCommand {
    private final List<Seat> seats;
    private final Map<Seat, Seat.BookingSnapshot> before = new LinkedHashMap<>();
    private final Map<Seat, Seat.BookingSnapshot> after = new LinkedHashMap<>();

    public ResetSeatsCommand(List<Seat> seats) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        this.seats = List.copyOf(seats);
    }

    @Override
    protected void doExecute() {
        before.clear();
        after.clear();
        for (Seat seat : seats) {
            before.put(seat, seat.bookingSnapshot());
            seat.reset();
            after.put(seat, seat.bookingSnapshot());
        }
    }

    @Override
    protected void doUndo() {
        for (Seat seat : seats) {
            if (!Objects.equals(seat.bookingSnapshot(), after.get(seat))) {
                throw new IllegalStateException("이후 좌석 상태가 바뀌어 되돌릴 수 없습니다.");
            }
        }
        before.forEach(Seat::restoreBookingSnapshot);
    }

    @Override
    public String getDescription() {
        return "좌석 전체 초기화";
    }
}
