package cse.oom.team14.seat.model;

public final class PhoneBoothSeatFactory extends SeatFactory {
    public PhoneBoothSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new PhoneBoothSeat(seatNumber, floor, zone);
    }
}
