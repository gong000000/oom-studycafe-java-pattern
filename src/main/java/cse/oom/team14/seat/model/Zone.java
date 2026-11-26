package cse.oom.team14.seat.model;

/** 구역별 좌석을 묶는 Composite다. */
public final class Zone extends SeatGroup<Seat> {
    private final int floor;
    private final int zone;

    public Zone(int floor, int zone) {
        super(positive(floor, "floor") + "F " + Seat.zoneLetter(positive(zone, "zone")) + "구역");
        this.floor = floor;
        this.zone = zone;
    }

    public void add(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        if (seat.getFloor() != floor || seat.getZone() != zone) {
            throw new IllegalArgumentException(seat.getSeatKey() + " 좌석은 " + getName() + "에 속하지 않습니다.");
        }
        addChild(seat);
    }

    public int getFloor() { return floor; }
    public int getZone() { return zone; }

    @Override
    int keyOf(Seat seat) { return seat.getSeatNumber(); }
}
