package cse.oom.team14.seat.model;

/** 스터디룸을 만드는 ConcreteCreator. */
public final class StudyRoomSeatFactory extends SeatFactory {
    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new StudyRoomSeat(seatNumber, floor, zone);
    }
}
