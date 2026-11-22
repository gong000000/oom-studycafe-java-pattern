package cse.oom.team14.seat.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
            Floor floor = floors.computeIfAbsent(seat.getFloor(), number -> {
                Floor created = new Floor(number);
                building.add(created);
                return created;
            });
            Zone zone = zones.computeIfAbsent(new FloorZone(seat.getFloor(), seat.getZone()), key -> {
                Zone created = new Zone(key.floor(), key.zone());
                floor.add(created);
                return created;
            });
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
