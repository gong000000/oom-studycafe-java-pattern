package cse.oom.team14.seat.state;

public final class CleaningState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final CleaningState INSTANCE = new CleaningState();

    private CleaningState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "퇴실정리중"; }
    @Override public SeatState clean() { return EmptyState.INSTANCE; }
}
