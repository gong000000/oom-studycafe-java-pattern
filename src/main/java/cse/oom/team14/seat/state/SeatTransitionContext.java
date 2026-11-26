package cse.oom.team14.seat.state;

/** 상태 전이 중 준비 키를 갱신하는 콜백 계약이다. */
public interface SeatTransitionContext {
    void clearReadyAfterCleanKey();

    void markReadyAfterCleanKey();
}
