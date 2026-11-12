package cse.oom.team14.seat.state;

public final class CleaningState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final CleaningState INSTANCE = new CleaningState();

    private CleaningState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.CLEANING; }
    @Override public SeatState clean() { return EmptyState.INSTANCE; }
}
