package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.SeatStatus;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public interface SeatComponent {
    String getName();

    int seatCount();

    Map<SeatStatus, Integer> statusCounts();

    List<Seat> seats();

    default List<? extends SeatComponent> children() {
        return List.of();
    }

    default int count(SeatStatus status) {
        if (status == null) throw new IllegalArgumentException("status must not be null");
        return statusCounts().getOrDefault(status, 0);
    }

    default List<Seat> seatsMatching(Predicate<Seat> predicate) {
        if (predicate == null) throw new IllegalArgumentException("predicate must not be null");
        return seats().stream().filter(predicate).toList();
    }
}
