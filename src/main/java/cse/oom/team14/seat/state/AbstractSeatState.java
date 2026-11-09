package cse.oom.team14.seat.state;

public abstract class AbstractSeatState implements SeatState {
    private static final long serialVersionUID = 1L;

    protected final SeatState illegal(String action) {
        throw new IllegalStateException("'" + getName() + "' 상태에서는 " + action + "할 수 없습니다.");
    }

    @Override public SeatState reserve()  { return illegal("예약"); }
    @Override public SeatState cancel()   { return illegal("예약 취소"); }
    @Override public SeatState checkIn()  { return illegal("입실"); }
    @Override public SeatState checkOut() { return illegal("퇴실"); }
    @Override public SeatState goOut()    { return illegal("외출"); }
    @Override public SeatState back()     { return illegal("복귀"); }
    @Override public SeatState clean()    { return illegal("청소 완료 처리"); }
}
