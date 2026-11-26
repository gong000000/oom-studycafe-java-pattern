package cse.oom.team14.seat.state;

import java.util.Map;
import java.util.function.Supplier;

/** 퇴실 정리 중 좌석 상태다. */
public final class CleaningState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;
    private static final Map<SeatOperation, Supplier<SeatState>> TRANSITIONS = Map.of(
            SeatOperation.CLEAN, () -> EmptyState.INSTANCE,
            SeatOperation.RESET, () -> EmptyState.INSTANCE);

    public static final CleaningState INSTANCE = new CleaningState();

    private CleaningState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.CLEANING; }
    @Override protected Map<SeatOperation, Supplier<SeatState>> transitions() { return TRANSITIONS; }
}
