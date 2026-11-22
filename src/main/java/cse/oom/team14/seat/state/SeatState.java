package cse.oom.team14.seat.state;

import java.io.Serializable;
import java.util.Optional;

public interface SeatState extends Serializable {
    SeatStatus status();

    SeatState reserve(SeatTransitionContext context);
    SeatState cancel(SeatTransitionContext context);
    SeatState checkIn(SeatTransitionContext context);
    SeatState checkOut(SeatTransitionContext context);
    SeatState goOut(SeatTransitionContext context);
    SeatState back(SeatTransitionContext context);
    SeatState clean(SeatTransitionContext context, String readyKey);
    SeatState reset(SeatTransitionContext context);

    boolean allows(SeatOperation operation);

    default boolean allowsExtension() { return false; }

    default Optional<SeatNotice> dueNotice() { return Optional.empty(); }
}
