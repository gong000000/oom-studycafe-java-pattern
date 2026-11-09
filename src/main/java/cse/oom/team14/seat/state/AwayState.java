package cse.oom.team14.seat.state;

public final class AwayState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final AwayState INSTANCE = new AwayState();

    private AwayState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "외출"; }
    @Override public SeatState back() { return OccupiedState.INSTANCE; }
}
