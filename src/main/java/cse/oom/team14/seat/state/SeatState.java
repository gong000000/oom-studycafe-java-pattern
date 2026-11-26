package cse.oom.team14.seat.state;

import java.io.Serializable;
import java.util.Optional;

/** 좌석 상태와 next 전이 계약을 정의한다. */
public interface SeatState extends Serializable {
    SeatStatus status();

    SeatState next(SeatOperation operation, SeatTransitionContext context);

    boolean allows(SeatOperation operation);

    default boolean allowsExtension() { return false; }

    default Optional<SeatNotice> dueNotice() { return Optional.empty(); }
}
