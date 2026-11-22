package cse.oom.team14.seat.model;

public final class StudyRoomSeatFactory extends SeatFactory {
    public StudyRoomSeatFactory() { }

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new StudyRoomSeat(seatNumber, floor, zone);
    }
}
