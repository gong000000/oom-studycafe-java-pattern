package cse.oom.team14.seat.model;

public final class OpenSeatFactory extends SeatFactory {
    public OpenSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new OpenSeat(seatNumber, floor, zone);
    }
}
