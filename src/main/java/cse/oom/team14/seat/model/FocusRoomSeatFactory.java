package cse.oom.team14.seat.model;

public final class FocusRoomSeatFactory extends SeatFactory {
    public static final FocusRoomSeatFactory INSTANCE = new FocusRoomSeatFactory();

    private FocusRoomSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new FocusRoomSeat(seatNumber, floor, zone);
    }
}
