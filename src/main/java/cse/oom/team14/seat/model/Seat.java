package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatState;
import java.awt.Color;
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

    public void reserve()  { state.reserve(this); }
    public void cancel()   { state.cancel(this); }
    public void checkIn()  { state.checkIn(this); }
    public void checkOut() { state.checkOut(this); }
    public void goOut()    { state.goOut(this); }
    public void back()     { state.back(this); }
    public void clean()    { state.clean(this); }

    public void reset()    { this.state = EmptyState.INSTANCE; }

    public void changeState(SeatState next) {
        if (next == null) throw new IllegalArgumentException("next state must not be null");
        this.state = next;
    }

    public SeatState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public Color getStateColor() { return state.getColor(); }
    public boolean isVacant() { return state.isEmpty(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }

    public String getDisplayName() {
        char zoneName = (char) ('A' + zone - 1);
        return floor + "F " + zoneName + "-" + seatNumber;
    }

    @Override
    public String toString() {
        return "Seat[floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + state.getName() + "]";
    }
}
