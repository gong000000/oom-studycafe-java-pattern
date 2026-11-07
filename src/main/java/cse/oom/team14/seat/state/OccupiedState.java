package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;

public class OccupiedState implements SeatState {
    @Override public String getName() { return "사용중"; }
    @Override public Color getColor() { return Color.GREEN; }
    @Override public boolean isEmpty() { return false; }
    @Override public void reserve(Seat seat) { throw new IllegalStateException("이미 사용 중인 좌석입니다."); }
    @Override public void cancel(Seat seat) { throw new IllegalStateException("예약 상태가 아닙니다."); }
    @Override public void checkIn(Seat seat) { throw new IllegalStateException("이미 입실한 좌석입니다."); }
    @Override public void checkOut(Seat seat) { seat.changeState(new CleaningState()); }
    @Override public void goOut(Seat seat) { seat.changeState(new AwayState()); }
    @Override public void back(Seat seat) { throw new IllegalStateException("외출 상태가 아닙니다."); }
    @Override public void clean(Seat seat) { throw new IllegalStateException("사용 중인 좌석은 정리할 수 없습니다."); }
}
