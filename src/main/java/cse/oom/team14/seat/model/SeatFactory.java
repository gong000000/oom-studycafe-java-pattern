package cse.oom.team14.seat.model;

import java.util.ArrayList;
import java.util.List;

public abstract class SeatFactory {
    public abstract Seat createSeat(int seatNumber, int floor, int zone);

    public final List<Seat> createDefaultLayout() {
        List<Seat> seats = new ArrayList<>();
        for (int i = 1; i <= 6; i++) seats.add(createSeat(i, 1, 1));
        for (int i = 7; i <= 12; i++) seats.add(createSeat(i, 1, 2));
        return seats;
    }
}
