package cse.oom.team14.seat.state;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertSame;

class SeatResetTransitionTest {
    private final SeatState[] allStates = {EmptyState.INSTANCE, ReservedState.INSTANCE, OccupiedState.INSTANCE,
            AwayState.INSTANCE, CleaningState.INSTANCE};

    @Test
    void resetIsATransitionHandledByEveryState() {
        for (SeatState state : allStates) {
            assertSame(EmptyState.INSTANCE, state.reset());
        }
    }
}
