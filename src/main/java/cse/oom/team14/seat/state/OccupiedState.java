package cse.oom.team14.seat.state;

public final class OccupiedState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final OccupiedState INSTANCE = new OccupiedState();

    private OccupiedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.OCCUPIED; }
    @Override public SeatState checkOut() { return CleaningState.INSTANCE; }
    @Override public SeatState goOut() { return AwayState.INSTANCE; }
    @Override public boolean allowsExtension() { return true; }
    @Override public java.util.Optional<SeatNotice> dueNotice() {
        return java.util.Optional.of(SeatNotice.CHECK_OUT_REMINDER);
    }
}
