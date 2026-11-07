package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;

public class ReservedState implements SeatState {
    private static final long serialVersionUID = 1L;

    
    public static final ReservedState INSTANCE = new ReservedState();

    private ReservedState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "예약"; }
    @Override public Color getColor() { return Color.YELLOW; }
    @Override public boolean isEmpty() { return false; }
    @Override public void reserve(Seat seat) { throw new IllegalStateException("이미 예약된 좌석입니다."); }
    @Override public void cancel(Seat seat) { seat.changeState(EmptyState.INSTANCE); }
    @Override public void checkIn(Seat seat) { seat.changeState(OccupiedState.INSTANCE); }
    @Override public void checkOut(Seat seat) { throw new IllegalStateException("입실 전에는 퇴실할 수 없습니다."); }
    @Override public void goOut(Seat seat) { throw new IllegalStateException("입실 전에는 외출할 수 없습니다."); }
    @Override public void back(Seat seat) { throw new IllegalStateException("외출 상태가 아닙니다."); }
    @Override public void clean(Seat seat) { throw new IllegalStateException("예약 중인 좌석은 정리할 수 없습니다."); }
}
