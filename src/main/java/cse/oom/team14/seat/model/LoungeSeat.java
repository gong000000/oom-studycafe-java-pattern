package cse.oom.team14.seat.model;

public final class LoungeSeat extends Seat {
    private static final long serialVersionUID = 1L;

    LoungeSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override public String getTypeName() { return "라운지석"; }
    @Override public int getCapacity() { return 2; }
    @Override public long getSurchargeWon() { return 1_500; }
    @Override public int minReservationHours() { return 2; }
    @Override public int maxReservationHours() { return 4; }
}
