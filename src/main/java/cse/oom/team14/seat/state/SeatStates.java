package cse.oom.team14.seat.state;

import java.util.List;

public final class SeatStates {
    private static final List<SeatState> ALL = List.of(
            EmptyState.INSTANCE,
            ReservedState.INSTANCE,
            OccupiedState.INSTANCE,
            AwayState.INSTANCE,
            CleaningState.INSTANCE);

    private SeatStates() {
    }

    public static List<SeatState> all() {
        return ALL;
    }

    public static SeatState empty() {
        return EmptyState.INSTANCE;
    }
}
