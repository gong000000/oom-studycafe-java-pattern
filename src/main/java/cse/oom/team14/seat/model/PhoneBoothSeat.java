package cse.oom.team14.seat.model;

/** 전화부스 좌석 유형이다. */
public final class PhoneBoothSeat extends Seat {
    private static final long serialVersionUID = 1L;

    PhoneBoothSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override public String getTypeName() { return "전화부스"; }
    @Override public int getCapacity() { return 1; }
    @Override public long getSurchargeWon() { return 500; }
    @Override public int maxReservationHours() { return 2; }
}
