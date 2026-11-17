package cse.oom.team14.seat.model;

public final class OpenSeat extends Seat {
    private static final long serialVersionUID = 1L;

    OpenSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override public String getTypeName() { return "오픈석"; }
    @Override public int getCapacity() { return 1; }
    @Override public long getSurchargeWon() { return 0; }
}
