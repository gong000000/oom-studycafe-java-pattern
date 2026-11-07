package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;

public class CleaningState implements SeatState {
    private static final long serialVersionUID = 1L;

    
    public static final CleaningState INSTANCE = new CleaningState();

    private CleaningState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "퇴실정리중"; }
    @Override public Color getColor() { return Color.GRAY; }
    @Override public boolean isEmpty() { return false; }
    @Override public void reserve(Seat seat) { throw new IllegalStateException("정리 중인 좌석입니다."); }
    @Override public void cancel(Seat seat) { throw new IllegalStateException("예약 상태가 아닙니다."); }
    @Override public void checkIn(Seat seat) { throw new IllegalStateException("정리 중인 좌석입니다."); }
    @Override public void checkOut(Seat seat) { throw new IllegalStateException("이미 퇴실했습니다."); }
    @Override public void goOut(Seat seat) { throw new IllegalStateException("정리 중인 좌석입니다."); }
    @Override public void back(Seat seat) { throw new IllegalStateException("정리 중인 좌석입니다."); }
    @Override public void clean(Seat seat) { seat.changeState(EmptyState.INSTANCE); }
}
