package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatState;
import java.io.Serializable;

public class Seat implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int seatNumber;
    private final int floor;
    private final int zone;
    private SeatState state;

    public Seat(int seatNumber, int floor, int zone) {
        if (seatNumber <= 0 || floor <= 0 || zone <= 0) {
            throw new IllegalArgumentException("seat/floor/zone must be positive");
        }
        this.seatNumber = seatNumber;
        this.floor = floor;
        this.zone = zone;
        this.state = EmptyState.INSTANCE;
    }

    public void reserve()  { state = state.reserve(); }
    public void cancel()   { state = state.cancel(); }
    public void checkIn()  { state = state.checkIn(); }
    public void checkOut() { state = state.checkOut(); }
    public void goOut()    { state = state.goOut(); }
    public void back()     { state = state.back(); }
    public void clean()    { state = state.clean(); }

    public void reset() { this.state = EmptyState.INSTANCE; }

    public void restore(SeatState previous) {
        if (previous == null) throw new IllegalArgumentException("previous state must not be null");
        this.state = previous;
    }

    public boolean isEmpty() { return state.isEmpty(); }
    public SeatState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }

    public String getSeatKey() {
        return floor + "F/" + zoneName() + "/" + seatNumber;
    }

    public String getDisplayName() {
        return floor + "F " + zoneName() + "-" + seatNumber;
    }

    private char zoneName() {
        return (char) ('A' + zone - 1);
    }

    @Override
    public String toString() {
        return "Seat[floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + state.getName() + "]";
    }
}
