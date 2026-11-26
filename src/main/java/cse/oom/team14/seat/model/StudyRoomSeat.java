package cse.oom.team14.seat.model;

/** 스터디룸 좌석 유형이다. */
public final class StudyRoomSeat extends Seat {
    private static final long serialVersionUID = 1L;

    StudyRoomSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override
    public String getTypeName() { return "스터디룸"; }

    @Override
    public int getCapacity() { return 4; }

    @Override
    public long getSurchargeWon() { return 2_000; }

    @Override
    public int maxReservationHours() { return 6; }
}
