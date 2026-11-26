package cse.oom.team14.seat.state;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** 외출 중 좌석 상태다. */
public final class AwayState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;
    private static final Map<SeatOperation, Supplier<SeatState>> TRANSITIONS =
            Map.of(SeatOperation.BACK, () -> OccupiedState.INSTANCE,
                    SeatOperation.RESET, () -> EmptyState.INSTANCE);

    public static final AwayState INSTANCE = new AwayState();

    private AwayState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.AWAY; }
    @Override public Optional<SeatNotice> dueNotice() { return Optional.of(SeatNotice.CHECK_OUT_REMINDER); }
    @Override protected Map<SeatOperation, Supplier<SeatState>> transitions() { return TRANSITIONS; }
}
