package cse.oom.team14.seat.model;

import java.util.ArrayList;
import java.util.List;

@FunctionalInterface

/** 좌석 생성 Factory Method 계약이다. */
public interface SeatFactory {
    Seat createSeat(int seatNumber, int floor, int zone);

    default List<Seat> createSeats(int from, int to, int floor, int zone) {
        if (from > to) throw new IllegalArgumentException("from must not exceed to");
        List<Seat> seats = new ArrayList<>();
        for (int i = from; i <= to; i++) seats.add(createSeat(i, floor, zone));
        return seats;
    }
}
