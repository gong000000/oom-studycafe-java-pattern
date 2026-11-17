package cse.oom.team14.seat.model;

public final class LoungeSeatFactory extends SeatFactory {
    public static final LoungeSeatFactory INSTANCE = new LoungeSeatFactory();

    private LoungeSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new LoungeSeat(seatNumber, floor, zone);
    }
}
