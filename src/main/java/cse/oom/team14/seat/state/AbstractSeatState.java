package cse.oom.team14.seat.state;

import cse.oom.team14.core.state.IllegalTransition;
import java.util.Map;
import java.util.function.Supplier;

public abstract class AbstractSeatState implements SeatState {
    private static final long serialVersionUID = 1L;

    protected abstract Map<SeatOperation, Supplier<SeatState>> transitions();

    @Override
    public SeatState reserve(SeatTransitionContext context) {
        SeatState next = next(SeatOperation.RESERVE);
        context.clearReadyAfterCleanKey();
        return next;
    }

    @Override public SeatState cancel(SeatTransitionContext context)   { return next(SeatOperation.CANCEL); }
    @Override public SeatState checkIn(SeatTransitionContext context)  { return next(SeatOperation.CHECK_IN); }
    @Override public SeatState checkOut(SeatTransitionContext context) { return next(SeatOperation.CHECK_OUT); }
    @Override public SeatState goOut(SeatTransitionContext context)    { return next(SeatOperation.GO_OUT); }
    @Override public SeatState back(SeatTransitionContext context)     { return next(SeatOperation.BACK); }

    @Override
    public SeatState clean(SeatTransitionContext context, String readyKey) {
        SeatState next = next(SeatOperation.CLEAN);
        context.markReadyAfterCleanKey(readyKey);
        return next;
    }

    @Override
    public SeatState reset(SeatTransitionContext context) {
        context.clearReadyAfterCleanKey();
        return SeatStates.empty();
    }

    @Override
    public boolean allows(SeatOperation operation) {
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        return operation == SeatOperation.RESET || transitions().containsKey(operation);
    }

    private SeatState next(SeatOperation operation) {
        Supplier<SeatState> next = transitions().get(operation);
        if (next == null) throw IllegalTransition.of(status().label(), operation.label());
        return next.get();
    }
}
