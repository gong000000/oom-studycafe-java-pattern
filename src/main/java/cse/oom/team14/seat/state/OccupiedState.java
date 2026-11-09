package cse.oom.team14.seat.state;

public final class OccupiedState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final OccupiedState INSTANCE = new OccupiedState();

    private OccupiedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "사용중"; }
    @Override public SeatState checkOut() { return CleaningState.INSTANCE; }
    @Override public SeatState goOut() { return AwayState.INSTANCE; }
}
