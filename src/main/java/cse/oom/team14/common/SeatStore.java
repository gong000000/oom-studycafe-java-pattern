package cse.oom.team14.common;

import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.util.List;

public interface SeatStore {
    void saveSeats(List<Seat> seats) throws IOException;
    List<Seat> loadSeats() throws IOException, ClassNotFoundException;
}
