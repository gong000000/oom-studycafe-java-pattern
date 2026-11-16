package cse.oom.team14.seat.model;

/** 오픈석(기본 {@link Seat})을 만드는 ConcreteCreator. */
public final class OpenSeatFactory extends SeatFactory {
    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return new Seat(seatNumber, floor, zone);
    }
}
