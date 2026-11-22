package cse.oom.team14;

import cse.oom.team14.seat.state.SeatTransitionContext;

public final class TestSeatTransitionContext implements SeatTransitionContext {
    public static final TestSeatTransitionContext INSTANCE = new TestSeatTransitionContext();

    private TestSeatTransitionContext() { }

    @Override public void clearReadyAfterCleanKey() { }

    @Override public void markReadyAfterCleanKey(String readyKey) { }
}
