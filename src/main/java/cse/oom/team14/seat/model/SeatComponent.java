package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.SeatStatus;
import java.util.List;
import java.util.Map;

public interface SeatComponent {
    String getName();

    int seatCount();

    int getCapacity();

    long getSurchargeWon();

    Map<SeatStatus, Integer> statusCounts();

    List<Seat> seats();
}
