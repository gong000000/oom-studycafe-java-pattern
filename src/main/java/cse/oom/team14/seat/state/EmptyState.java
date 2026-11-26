package cse.oom.team14.seat.state;

import java.util.Map;
import java.util.function.Supplier;

/** 빈 좌석 상태다. */
public final class EmptyState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;
    private static final Map<SeatOperation, Supplier<SeatState>> TRANSITIONS = Map.of(
            SeatOperation.RESERVE, () -> ReservedState.INSTANCE,
            SeatOperation.RESET, () -> EmptyState.INSTANCE);

    public static final EmptyState INSTANCE = new EmptyState();

    private EmptyState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.EMPTY; }
    @Override protected Map<SeatOperation, Supplier<SeatState>> transitions() { return TRANSITIONS; }
}
