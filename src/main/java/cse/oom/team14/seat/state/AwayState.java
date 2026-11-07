package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;

public class AwayState implements SeatState {
    private static final long serialVersionUID = 1L;

    
    public static final AwayState INSTANCE = new AwayState();

    private AwayState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "외출"; }
    @Override public Color getColor() { return Color.ORANGE; }
    @Override public boolean isEmpty() { return false; }
    @Override public void reserve(Seat seat) { throw new IllegalStateException("외출 중인 좌석은 예약할 수 없습니다."); }
    @Override public void cancel(Seat seat) { throw new IllegalStateException("예약 상태가 아닙니다."); }
    @Override public void checkIn(Seat seat) { throw new IllegalStateException("외출 중에는 다시 입실할 수 없습니다."); }
    @Override public void checkOut(Seat seat) { throw new IllegalStateException("외출 중에는 퇴실할 수 없습니다."); }
    @Override public void goOut(Seat seat) { throw new IllegalStateException("이미 외출 중입니다."); }
    @Override public void back(Seat seat) { seat.changeState(OccupiedState.INSTANCE); }
    @Override public void clean(Seat seat) { throw new IllegalStateException("외출 중인 좌석은 정리할 수 없습니다."); }
}
