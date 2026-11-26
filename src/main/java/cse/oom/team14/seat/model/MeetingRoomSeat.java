package cse.oom.team14.seat.model;

/** 회의실 좌석 유형이다. */
public final class MeetingRoomSeat extends Seat {
    private static final long serialVersionUID = 1L;

    MeetingRoomSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override public String getTypeName() { return "회의실"; }
    @Override public int getCapacity() { return 6; }
    @Override public long getSurchargeWon() { return 3_000; }
    @Override public int minReservationHours() { return 2; }
    @Override public int maxReservationHours() { return 6; }
}
