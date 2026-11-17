package cse.oom.team14.seat.state;

import cse.oom.team14.core.state.IllegalTransition;
import java.util.Map;
import java.util.function.Supplier;

public abstract class AbstractSeatState implements SeatState {
    private static final long serialVersionUID = 1L;

    protected abstract Map<SeatOperation, Supplier<SeatState>> transitions();

    @Override public SeatState reserve()  { return next(SeatOperation.RESERVE); }
    @Override public SeatState cancel()   { return next(SeatOperation.CANCEL); }
    @Override public SeatState checkIn()  { return next(SeatOperation.CHECK_IN); }
    @Override public SeatState checkOut() { return next(SeatOperation.CHECK_OUT); }
    @Override public SeatState goOut()    { return next(SeatOperation.GO_OUT); }
    @Override public SeatState back()     { return next(SeatOperation.BACK); }
    @Override public SeatState clean()    { return next(SeatOperation.CLEAN); }
    @Override public SeatState reset()    { return next(SeatOperation.RESET); }

    @Override
    public boolean allows(SeatOperation operation) {
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        return transitions().containsKey(operation);
    }

    private SeatState next(SeatOperation operation) {
        Supplier<SeatState> next = transitions().get(operation);
        if (next == null) throw IllegalTransition.of(status().label(), operation.label());
        return next.get();
    }
}
