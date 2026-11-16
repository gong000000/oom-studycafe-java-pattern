package cse.oom.team14.seat.state;

import java.io.Serializable;

public interface SeatState extends Serializable {
    SeatStatus status();
    default String getName() { return status().label(); }
    default boolean hasStatus(SeatStatus status) { return status() == status; }
    default boolean isEmpty() { return false; }

    SeatState reserve();
    SeatState cancel();
    SeatState checkIn();
    SeatState checkOut();
    SeatState goOut();
    SeatState back();
    SeatState clean();
    SeatState reset();


    default boolean allowsExtension() { return false; }

    default java.util.Optional<SeatNotice> dueNotice() { return java.util.Optional.empty(); }
}
