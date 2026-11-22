package cse.oom.team14.seat.state;

public interface SeatTransitionContext {
    SeatTransitionContext NOOP = new SeatTransitionContext() {
        @Override public void clearReadyAfterCleanKey() { }
        @Override public void markReadyAfterCleanKey(String readyKey) { }
    };

    void clearReadyAfterCleanKey();

    void markReadyAfterCleanKey(String readyKey);
}
