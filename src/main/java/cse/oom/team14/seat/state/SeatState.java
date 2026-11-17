package cse.oom.team14.seat.state;

import java.io.Serializable;
import java.util.Optional;

public interface SeatState extends Serializable {
    SeatStatus status();

    SeatState reserve();
    SeatState cancel();
    SeatState checkIn();
    SeatState checkOut();
    SeatState goOut();
    SeatState back();
    SeatState clean();
    SeatState reset();

    boolean allows(SeatOperation operation);

    default boolean allowsExtension() { return false; }

    default Optional<SeatNotice> dueNotice() { return Optional.empty(); }
}
