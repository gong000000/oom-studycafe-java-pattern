package cse.oom.team14.seat.state;

public interface SeatTransitionContext {
    void clearReadyAfterCleanKey();

    void markReadyAfterCleanKey(String readyKey);
}
