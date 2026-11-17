package cse.oom.team14.seat.model;

public final class MeetingRoomSeatFactory extends SeatFactory {
    public static final MeetingRoomSeatFactory INSTANCE = new MeetingRoomSeatFactory();

    private MeetingRoomSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new MeetingRoomSeat(seatNumber, floor, zone);
    }
}
