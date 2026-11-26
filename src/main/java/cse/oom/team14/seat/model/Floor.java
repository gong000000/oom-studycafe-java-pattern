package cse.oom.team14.seat.model;

import java.util.List;

/** 층별 Zone을 묶는 Composite다. */
public final class Floor extends SeatGroup<Zone> {
    private final int number;

    public Floor(int number) {
        super(positive(number, "floor") + "F");
        this.number = number;
    }

    public void add(Zone zone) {
        if (zone == null) throw new IllegalArgumentException("zone must not be null");
        if (zone.getFloor() != number) {
            throw new IllegalArgumentException(zone.getName() + "은 " + getName() + "에 속하지 않습니다.");
        }
        addChild(zone);
    }

    public int getNumber() { return number; }
    public List<Zone> getZones() { return getChildren(); }

    @Override
    int keyOf(Zone zone) { return zone.getZone(); }
}
