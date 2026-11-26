package cse.oom.team14.seat.state;

import cse.oom.team14.core.state.TableTransitions;
import java.util.Map;
import java.util.function.Supplier;

/** 좌석 전이표를 해석하는 State 골격이다. */
public abstract class AbstractSeatState implements SeatState {
    private static final long serialVersionUID = 1L;

    protected abstract Map<SeatOperation, Supplier<SeatState>> transitions();

    @Override
    public final SeatState next(SeatOperation operation, SeatTransitionContext context) {
        if (context == null) throw new IllegalArgumentException("전이 컨텍스트가 필요합니다.");
        SeatState next = TableTransitions.next(transitions(), operation, status().label());
        switch (operation) {
            case CLEAN -> context.markReadyAfterCleanKey();
            case RESERVE, RESET -> context.clearReadyAfterCleanKey();
            default -> { }
        }
        return next;
    }

    @Override
    public final boolean allows(SeatOperation operation) {
        return TableTransitions.allows(transitions(), operation);
    }
}
