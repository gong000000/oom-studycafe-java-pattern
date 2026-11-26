package cse.oom.team14.seat.model;

/** 포커스룸 좌석 유형이다. */
public final class FocusRoomSeat extends Seat {
    private static final long serialVersionUID = 1L;

    FocusRoomSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override
    public String getTypeName() { return "포커스룸"; }

    @Override
    public int getCapacity() { return 1; }

    @Override
    public long getSurchargeWon() { return 1_000; }

    @Override
    public int maxReservationHours() { return 6; }
}
