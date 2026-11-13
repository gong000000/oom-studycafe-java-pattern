package cse.oom.team14.seat.state;

import cse.oom.team14.common.state.IllegalTransition;

public abstract class AbstractSeatState implements SeatState {
    private static final long serialVersionUID = 1L;

    protected final SeatState illegal(String action) {
        throw IllegalTransition.of(getName(), action);
    }

    @Override public SeatState reserve()  { return illegal("예약"); }
    @Override public SeatState cancel()   { return illegal("예약 취소"); }
    @Override public SeatState checkIn()  { return illegal("입실"); }
    @Override public SeatState checkOut() { return illegal("퇴실"); }
    @Override public SeatState goOut()    { return illegal("외출"); }
    @Override public SeatState back()     { return illegal("복귀"); }
    @Override public SeatState clean()    { return illegal("청소 완료 처리"); }

    @Override public SeatState reset()    { return EmptyState.INSTANCE; }
}
