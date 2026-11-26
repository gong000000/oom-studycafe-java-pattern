package cse.oom.team14.seat.state;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** 사용 중 좌석 상태다. */
public final class OccupiedState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;
    private static final Map<SeatOperation, Supplier<SeatState>> TRANSITIONS = Map.of(
            SeatOperation.CHECK_OUT, () -> CleaningState.INSTANCE,
            SeatOperation.GO_OUT, () -> AwayState.INSTANCE,
            SeatOperation.RESET, () -> EmptyState.INSTANCE);

    public static final OccupiedState INSTANCE = new OccupiedState();

    private OccupiedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.OCCUPIED; }
    @Override public Optional<SeatNotice> dueNotice() { return Optional.of(SeatNotice.CHECK_OUT_REMINDER); }
    @Override public boolean allowsExtension() { return true; }
    @Override protected Map<SeatOperation, Supplier<SeatState>> transitions() { return TRANSITIONS; }
}
