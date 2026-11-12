package cse.oom.team14.seat.model;

public final class StandardSeatFactory extends SeatFactory {
    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new Seat(seatNumber, floor, zone);
    }
}
