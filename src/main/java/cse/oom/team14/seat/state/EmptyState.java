package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;

public class EmptyState implements SeatState {
    private static final long serialVersionUID = 1L;

    
    public static final EmptyState INSTANCE = new EmptyState();

    private EmptyState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "빈좌석"; }
    @Override public Color getColor() { return Color.WHITE; }
    @Override public boolean isEmpty() { return true; }
    @Override public void reserve(Seat seat) { seat.changeState(ReservedState.INSTANCE); }
    @Override public void cancel(Seat seat) { throw new IllegalStateException("예약 중인 좌석만 취소할 수 있습니다."); }
    @Override public void checkIn(Seat seat) { throw new IllegalStateException("예약 없이 입실할 수 없습니다."); }
    @Override public void checkOut(Seat seat) { throw new IllegalStateException("사용 중이 아닌 좌석은 퇴실할 수 없습니다."); }
    @Override public void goOut(Seat seat) { throw new IllegalStateException("사용 중이 아닌 좌석은 외출할 수 없습니다."); }
    @Override public void back(Seat seat) { throw new IllegalStateException("외출 상태가 아닙니다."); }
    @Override public void clean(Seat seat) { throw new IllegalStateException("빈 좌석은 정리할 수 없습니다."); }
}
