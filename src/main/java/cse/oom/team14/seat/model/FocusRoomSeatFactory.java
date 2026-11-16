package cse.oom.team14.seat.model;

/** 포커스룸을 만드는 ConcreteCreator. */
public final class FocusRoomSeatFactory extends SeatFactory {
    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new FocusRoomSeat(seatNumber, floor, zone);
    }
}
