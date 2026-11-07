package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import java.awt.Color;
import java.io.Serializable;

public interface SeatState extends Serializable {
    String getName();
    Color getColor();
    boolean isEmpty();
    void reserve(Seat seat);
    void cancel(Seat seat);
    void checkIn(Seat seat);
    void checkOut(Seat seat);
    void goOut(Seat seat);
    void back(Seat seat);
    void clean(Seat seat);
}
