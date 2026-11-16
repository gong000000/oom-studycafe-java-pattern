package cse.oom.team14.seat.state;

public final class AwayState extends AbstractSeatState {
    private static final long serialVersionUID = 1L;

    public static final AwayState INSTANCE = new AwayState();

    private AwayState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public SeatStatus status() { return SeatStatus.AWAY; }
    @Override public SeatState back() { return OccupiedState.INSTANCE; }
    @Override public java.util.Optional<SeatNotice> dueNotice() {
        return java.util.Optional.of(SeatNotice.CHECK_OUT_REMINDER);
    }
}
