package cse.oom.team14.seat.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 층을 묶는 최상위 Composite다. */
public final class Building extends SeatGroup<Floor> {
    public Building() {
        super("전체");
    }

    private record FloorZone(int floor, int zone) { }

    public static Building from(List<Seat> seats) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        Building building = new Building();
        Map<Integer, Floor> floors = new HashMap<>();
        Map<FloorZone, Zone> zones = new HashMap<>();
        for (Seat seat : seats) {
            Floor floor = floors.get(seat.getFloor());
            if (floor == null) {
                floor = new Floor(seat.getFloor());
                floors.put(seat.getFloor(), floor);
                building.add(floor);
            }
            FloorZone key = new FloorZone(seat.getFloor(), seat.getZone());
            Zone zone = zones.get(key);
            if (zone == null) {
                zone = new Zone(key.floor(), key.zone());
                zones.put(key, zone);
                floor.add(zone);
            }
            zone.add(seat);
        }
        return building;
    }

    public void add(Floor floor) {
        if (floor == null) throw new IllegalArgumentException("floor must not be null");
        addChild(floor);
    }

    public List<Floor> getFloors() { return getChildren(); }

    @Override
    int keyOf(Floor floor) { return floor.getNumber(); }
}
