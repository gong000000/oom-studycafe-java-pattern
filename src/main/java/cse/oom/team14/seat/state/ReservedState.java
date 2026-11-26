package cse.oom.team14.seat.state;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** 예약된 좌석 상태다. */
public final class ReservedState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;
    private static final Map<SeatOperation, Supplier<SeatState>> TRANSITIONS = Map.of(
            SeatOperation.CANCEL, () -> EmptyState.INSTANCE,
            SeatOperation.CHECK_IN, () -> OccupiedState.INSTANCE,
            SeatOperation.RESET, () -> EmptyState.INSTANCE);

    public static final ReservedState INSTANCE = new ReservedState();

    private ReservedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.RESERVED; }
    @Override public Optional<SeatNotice> dueNotice() { return Optional.of(SeatNotice.CHECK_IN_AVAILABLE); }
    @Override protected Map<SeatOperation, Supplier<SeatState>> transitions() { return TRANSITIONS; }
}
