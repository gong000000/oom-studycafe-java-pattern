package cse.oom.team14.seat.state;

import java.io.Serializable;

public interface SeatState extends Serializable {
    SeatStatus status();
    default String getName() { return status().label(); }

    SeatState reserve();
    SeatState cancel();
    SeatState checkIn();
    SeatState checkOut();
    SeatState goOut();
    SeatState back();
    SeatState clean();

    default boolean isEmpty() { return false; }
}
