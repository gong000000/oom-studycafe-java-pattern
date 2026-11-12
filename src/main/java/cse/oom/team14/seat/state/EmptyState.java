package cse.oom.team14.seat.state;

public final class EmptyState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final EmptyState INSTANCE = new EmptyState();

    private EmptyState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.EMPTY; }
    @Override public boolean isEmpty() { return true; }
    @Override public SeatState reserve() { return ReservedState.INSTANCE; }
}
