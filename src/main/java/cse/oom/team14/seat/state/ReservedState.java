package cse.oom.team14.seat.state;

public final class ReservedState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final ReservedState INSTANCE = new ReservedState();

    private ReservedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.RESERVED; }
    @Override public SeatState cancel() { return EmptyState.INSTANCE; }
    @Override public SeatState checkIn() { return OccupiedState.INSTANCE; }
    @Override public java.util.Optional<SeatNotice> dueNotice() {
        return java.util.Optional.of(SeatNotice.CHECK_IN_AVAILABLE);
    }
}
