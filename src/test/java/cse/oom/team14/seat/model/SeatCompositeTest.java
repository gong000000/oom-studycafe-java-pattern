package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.SeatStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatCompositeTest {
    private static Building standardBuilding() {
        return Building.from(SeatLayout.standard().build());
    }

    @Test
    void treeFollowsBuildingFloorZoneSeat() {
        Building building = standardBuilding();

        assertEquals("전체", building.getName());
        assertEquals(List.of("1F", "2F", "3F"), building.getFloors().stream().map(Floor::getName).toList());
        assertEquals(List.of("1F A구역", "1F B구역"),
                building.getFloors().get(0).getZones().stream().map(Zone::getName).toList());
        assertEquals(List.of("2F A구역", "2F B구역", "2F C구역"),
                building.getFloors().get(1).getZones().stream().map(Zone::getName).toList());
        assertEquals(List.of("3F A구역", "3F B구역", "3F C구역"),
                building.getFloors().get(2).getZones().stream().map(Zone::getName).toList());
    }

    @Test
    void childrenAreReadableThroughTheComponentContract() {
        Building building = standardBuilding();

        assertEquals(3, building.children().size());
        assertEquals(building.getFloors(), building.children());
        assertEquals(2, building.getFloors().get(0).children().size());
        assertEquals(building.getFloors().get(0).getZones(), building.getFloors().get(0).children());
        assertEquals(6, building.getFloors().get(0).getZones().get(0).children().size());
        assertTrue(building.getFloors().get(0).getZones().get(0).children().stream().allMatch(Seat.class::isInstance));
    }

    @Test
    void rootAggregatesSeatCountsRecursively() {
        Building building = standardBuilding();

        assertEquals(46, building.seatCount());
        assertEquals(46, building.seats().size());
        assertEquals(46, building.statusCounts().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void eachLevelAggregatesItsOwnSubtree() {
        Building building = standardBuilding();
        Floor first = building.getFloors().get(0);
        Floor second = building.getFloors().get(1);
        Floor third = building.getFloors().get(2);

        assertEquals(12, first.seatCount());
        assertEquals(16, second.seatCount());
        assertEquals(18, third.seatCount());

        Zone firstB = first.getZones().get(1);
        assertEquals(6, firstB.seatCount());
        assertEquals(List.of(7, 8, 9, 10, 11, 12),
                firstB.seats().stream().map(Seat::getSeatNumber).toList());
    }

    @Test
    void everyCompositeEqualsTheSumOfItsChildren() {
        Building building = standardBuilding();
        int floorSeats = 0;
        for (Floor floor : building.getFloors()) {
            int zoneSeats = 0;
            for (Zone zone : floor.getZones()) {
                zoneSeats += zone.seatCount();
                assertEquals(zone.seatCount(), zone.seats().size());
            }
            assertEquals(floor.seatCount(), zoneSeats);
            assertEquals(floor.seatCount(), floor.seats().size());
            floorSeats += floor.seatCount();
        }
        assertEquals(building.seatCount(), floorSeats);
        assertEquals(building.seatCount(), building.seats().size());
    }

    @Test
    void rootCoversExactlyTheLeavesItWasBuiltFrom() {
        List<Seat> seats = SeatLayout.standard().build();
        Building building = Building.from(seats);

        assertEquals(seats.size(), building.seats().size());
        assertEquals(seats.stream().map(Seat::getSeatKey).sorted().toList(),
                building.seats().stream().map(Seat::getSeatKey).sorted().toList());
    }

    @Test
    void statusCountsFollowTheLiveSeatStates() {
        List<Seat> seats = SeatLayout.standard().build();
        Building building = Building.from(seats);
        Zone firstA = building.getFloors().get(0).getZones().get(0);
        Floor first = building.getFloors().get(0);

        assertEquals(6, firstA.statusCounts().get(SeatStatus.EMPTY));
        assertEquals(46, building.statusCounts().get(SeatStatus.EMPTY));

        seats.get(0).reserve();
        seats.get(1).reserve();
        seats.get(1).checkIn();
        seats.get(6).reserve();

        assertEquals(4, firstA.statusCounts().get(SeatStatus.EMPTY));
        assertEquals(1, firstA.statusCounts().get(SeatStatus.RESERVED));
        assertEquals(1, firstA.statusCounts().get(SeatStatus.OCCUPIED));
        assertEquals(2, first.statusCounts().get(SeatStatus.RESERVED));
        assertEquals(1, first.statusCounts().get(SeatStatus.OCCUPIED));
        assertEquals(9, first.statusCounts().get(SeatStatus.EMPTY));
        assertEquals(43, building.statusCounts().get(SeatStatus.EMPTY));
        assertEquals(46, building.statusCounts().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void statusCountsListEveryStatusAndCannotBeModified() {
        Map<SeatStatus, Integer> counts = standardBuilding().statusCounts();

        assertEquals(SeatStatus.values().length, counts.size());
        assertEquals(0, counts.get(SeatStatus.CLEANING));
        assertThrows(UnsupportedOperationException.class, () -> counts.put(SeatStatus.EMPTY, 0));
    }

    @Test
    void uniformQueriesWorkForLeavesAndEveryCompositeLevel() {
        Building building = standardBuilding();
        Floor floor = building.getFloors().get(0);
        Zone zone = floor.getZones().get(0);

        assertEquals(6, zone.count(SeatStatus.EMPTY));
        assertEquals(12, floor.count(SeatStatus.EMPTY));
        assertEquals(46, building.count(SeatStatus.EMPTY));
        assertTrue(zone.seatsMatching(seat -> seat.getSeatNumber() > 10).isEmpty());
        assertEquals(2, floor.getZones().get(1).seatsMatching(seat -> seat.getSeatNumber() >= 11).size());
        assertEquals(46, building.seatsMatching(seat -> true).size());
    }

    @Test
    void aSeatIsALeafThatAnswersTheSameQuestions() {
        Seat seat = SeatFactories.focusRoom().createSeat(5, 1, 1);

        assertEquals(1, seat.seatCount());
        assertEquals(List.of(seat), seat.seats());
        assertEquals(seat.getDisplayName(), seat.getName());
        assertEquals(1, seat.statusCounts().get(SeatStatus.EMPTY));
        assertEquals(0, seat.statusCounts().get(SeatStatus.RESERVED));
        seat.reserve();
        assertEquals(1, seat.statusCounts().get(SeatStatus.RESERVED));
    }

    @Test
    void clientsTreatLeafAndCompositesUniformly() {
        Building building = standardBuilding();
        Floor floor = building.getFloors().get(0);
        Zone zone = floor.getZones().get(0);
        Seat seat = zone.seats().get(0);

        assertConsistent(seat, 1);
        assertConsistent(zone, 6);
        assertConsistent(floor, 12);
        assertConsistent(building, 46);
    }

    private static void assertConsistent(SeatComponent component, int expectedSeats) {
        assertEquals(expectedSeats, component.seatCount());
        assertEquals(expectedSeats, component.seats().size());
        assertEquals(expectedSeats, component.statusCounts().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void seatsComeBackInFloorZoneSeatNumberOrderWhateverTheInputOrder() {
        List<Seat> shuffled = new ArrayList<>(SeatLayout.standard().build());
        Collections.reverse(shuffled);

        Building building = Building.from(shuffled);

        List<String> keys = building.seats().stream().map(Seat::getSeatKey).toList();
        List<String> expected = SeatLayout.standard().build().stream().map(Seat::getSeatKey).toList();
        assertEquals(expected, keys);
    }

    @Test
    void anEmptySeatListGivesAnEmptyBuilding() {
        Building building = Building.from(List.of());

        assertEquals(0, building.seatCount());
        assertTrue(building.getFloors().isEmpty());
        assertTrue(building.seats().isEmpty());
        assertEquals(0, building.statusCounts().get(SeatStatus.EMPTY));
    }

    @Test
    void examLayoutBuildsItsOwnTree() {
        Building building = Building.from(SeatLayout.exam().build());

        assertEquals(48, building.seatCount());
        assertEquals(3, building.getFloors().size());
    }

    @Test
    void groupsRejectMembersThatBelongElsewhere() {
        Zone zone = new Zone(1, 1);
        Floor floor = new Floor(1);
        Seat otherZoneSeat = SeatFactories.open().createSeat(1, 1, 2);

        assertThrows(IllegalArgumentException.class, () -> zone.add(otherZoneSeat));
        assertThrows(IllegalArgumentException.class, () -> floor.add(new Zone(2, 1)));
        assertThrows(IllegalArgumentException.class, () -> zone.add(null));
        assertThrows(IllegalArgumentException.class, () -> floor.add(null));
        assertThrows(IllegalArgumentException.class, () -> new Building().add(null));
        assertThrows(IllegalArgumentException.class, () -> new Zone(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Floor(0));
        assertThrows(IllegalArgumentException.class, () -> Building.from(null));
    }

    @Test
    void groupsRejectDuplicateMembers() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        Seat sameNumber = SeatFactories.open().createSeat(1, 1, 1);
        Zone zone = new Zone(1, 1);
        zone.add(seat);
        Floor floor = new Floor(1);
        floor.add(new Zone(1, 1));
        Building building = new Building();
        building.add(new Floor(1));

        assertThrows(IllegalArgumentException.class, () -> zone.add(seat));
        assertThrows(IllegalArgumentException.class, () -> zone.add(sameNumber));
        assertThrows(IllegalArgumentException.class, () -> floor.add(new Zone(1, 1)));
        assertThrows(IllegalArgumentException.class, () -> building.add(new Floor(1)));
        assertEquals(1, zone.seatCount());
        assertEquals(1, floor.getZones().size());
        assertEquals(1, building.getFloors().size());
    }

    @Test
    void buildingFromRejectsAListThatRepeatsASeat() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> Building.from(List.of(seat, seat)));
    }

    @Test
    void aRejectedDuplicateLeavesTheTreeUnchanged() {
        Zone zone = new Zone(1, 1);
        zone.add(SeatFactories.open().createSeat(1, 1, 1));
        zone.add(SeatFactories.open().createSeat(2, 1, 1));

        assertThrows(IllegalArgumentException.class, () -> zone.add(SeatFactories.open().createSeat(2, 1, 1)));

        assertEquals(2, zone.seatCount());
        assertEquals(List.of(1, 2), zone.seats().stream().map(Seat::getSeatNumber).toList());
    }

    @Test
    void childListsCannotBeUsedToBypassTheTypedAddMethods() {
        Building building = standardBuilding();

        assertThrows(UnsupportedOperationException.class, () -> building.getFloors().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> building.getFloors().get(0).getZones().clear());
        assertEquals(46, building.seatCount());
    }

    @Test
    void groupsKeepTheSameSeatInstancesNotCopies() {
        List<Seat> seats = SeatLayout.standard().build();

        Building building = Building.from(seats);

        for (int i = 0; i < seats.size(); i++) {
            assertSame(seats.get(i), building.seats().get(i));
        }
    }

    @Test
    void aNewSeatKindJoinsTheTreeWithoutChangingTheCompositeClasses() {
        class KaraokeSeat extends Seat {
            private static final long serialVersionUID = 1L;

            KaraokeSeat(int seatNumber, int floor, int zone) {
                super(seatNumber, floor, zone);
            }

            @Override public String getTypeName() { return "노래방석"; }
            @Override public int getCapacity() { return 5; }
            @Override public long getSurchargeWon() { return 4_000; }
        }
        List<Seat> seats = new ArrayList<>(SeatLayout.standard().build());
        seats.add(new KaraokeSeat(1, 4, 1));
        seats.add(new KaraokeSeat(2, 4, 1));

        Building building = Building.from(seats);

        assertEquals(4, building.getFloors().size());
        Floor fourth = building.getFloors().get(3);
        assertEquals(2, fourth.seatCount());
        assertEquals(10, fourth.seats().stream().mapToInt(Seat::getCapacity).sum());
        assertEquals(8_000, fourth.seats().stream().mapToLong(Seat::getSurchargeWon).sum());
        assertEquals(48, building.seatCount());
        assertEquals(88, building.seats().stream().mapToInt(Seat::getCapacity).sum());
        assertEquals(40_000, building.seats().stream().mapToLong(Seat::getSurchargeWon).sum());
    }
}
