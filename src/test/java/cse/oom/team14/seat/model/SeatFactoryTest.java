package cse.oom.team14.seat.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatFactoryTest {
    @Test
    void standardFactoryCreatesTheDefaultLayout() {
        List<Seat> seats = new StandardSeatFactory().createDefaultLayout();

        assertEquals(12, seats.size());
        assertEquals(1, seats.get(0).getSeatNumber());
        assertEquals(1, seats.get(0).getZone());
        assertEquals(12, seats.get(11).getSeatNumber());
        assertEquals(2, seats.get(11).getZone());
        assertTrue(seats.get(0).isEmpty());
    }

    @Test
    void theFactoryMethodDecidesWhichSeatIsCreated() {
        SeatFactory factory = new SeatFactory() {
            @Override
            public Seat createSeat(int seatNumber, int floor, int zone) {
                return new Seat(seatNumber + 100, floor, zone);
            }
        };

        assertEquals(101, factory.createSeat(1, 1, 1).getSeatNumber());
    }

    @Test
    void theDefaultLayoutIsBuiltThroughTheFactory() {
        SeatFactory factory = new SeatFactory() {
            @Override
            public Seat createSeat(int seatNumber, int floor, int zone) {
                return new Seat(seatNumber + 100, floor, zone);
            }
        };

        List<Seat> seats = factory.createDefaultLayout();

        assertEquals(12, seats.size());
        assertEquals(101, seats.get(0).getSeatNumber());
        assertEquals(112, seats.get(11).getSeatNumber());
    }

    @Test
    void eachConcreteFactoryCreatesItsOwnProduct() {
        assertEquals(Seat.class, new OpenSeatFactory().createSeat(1, 1, 1).getClass());
        assertInstanceOf(FocusRoomSeat.class, new FocusRoomSeatFactory().createSeat(1, 1, 1));
        assertInstanceOf(StudyRoomSeat.class, new StudyRoomSeatFactory().createSeat(1, 1, 1));
    }

    @Test
    void seatTypeNamesFollowThePlan() {
        assertEquals("오픈석", new OpenSeatFactory().createSeat(1, 1, 1).getTypeName());
        assertEquals("포커스룸", new FocusRoomSeatFactory().createSeat(1, 1, 1).getTypeName());
        assertEquals("스터디룸", new StudyRoomSeatFactory().createSeat(1, 1, 1).getTypeName());
    }

    @Test
    void defaultLayoutPlacesEachTypeWhereDocumented() {
        List<Seat> seats = new StandardSeatFactory().createDefaultLayout();

        for (int no = 1; no <= 12; no++) {
            Seat seat = seats.get(no - 1);
            String expected = (no == 5 || no == 6) ? "포커스룸" : (no == 7 || no == 8) ? "스터디룸" : "오픈석";
            assertEquals(no, seat.getSeatNumber());
            assertEquals(expected, seat.getTypeName(), "seat " + no);
            assertEquals(1, seat.getFloor());
            assertEquals(no <= 6 ? 1 : 2, seat.getZone());
            assertTrue(seat.isEmpty());
        }
    }

    @Test
    void defaultLayoutHasNoDuplicateSeatKeys() {
        Set<String> keys = new HashSet<>();
        for (Seat seat : new StandardSeatFactory().createDefaultLayout()) {
            assertTrue(keys.add(seat.getSeatKey()), seat.getSeatKey());
        }
    }

    @Test
    void standardFactoryCreatesOpenSeatsForSingleSeatRequests() {
        assertEquals("오픈석", new StandardSeatFactory().createSeat(5, 1, 1).getTypeName());
    }

    @Test
    void aSingleKindFactoryFillsTheWholeDefaultLayoutWithThatKind() {
        List<Seat> seats = new StudyRoomSeatFactory().createDefaultLayout();

        assertEquals(12, seats.size());
        assertTrue(seats.stream().allMatch(s -> s instanceof StudyRoomSeat));
    }

    @Test
    void createSeatsBuildsAConsecutiveRange() {
        List<Seat> seats = new StudyRoomSeatFactory().createSeats(3, 5, 2, 1);

        assertEquals(3, seats.size());
        assertEquals(3, seats.get(0).getSeatNumber());
        assertEquals(5, seats.get(2).getSeatNumber());
        assertEquals(2, seats.get(0).getFloor());
        assertTrue(seats.stream().allMatch(s -> s instanceof StudyRoomSeat));
        assertThrows(IllegalArgumentException.class, () -> new OpenSeatFactory().createSeats(5, 3, 1, 1));
    }

    @Test
    void aNewSeatKindNeedsOnlyNewClasses() {
        class LoungeSeat extends Seat {
            private static final long serialVersionUID = 1L;
            LoungeSeat(int no, int floor, int zone) { super(no, floor, zone); }
            @Override public String getTypeName() { return "라운지석"; }
        }
        SeatFactory loungeFactory = new SeatFactory() {
            @Override
            public Seat createSeat(int no, int floor, int zone) { return new LoungeSeat(no, floor, zone); }
        };

        List<Seat> seats = loungeFactory.createDefaultLayout();

        assertEquals(12, seats.size());
        assertEquals("라운지석", seats.get(0).getTypeName());
    }

    @Test
    void seatKindSurvivesSerialization() throws Exception {
        Seat focus = new FocusRoomSeatFactory().createSeat(5, 1, 1);
        focus.reserve();
        Seat study = new StudyRoomSeatFactory().createSeat(7, 1, 2);
        Seat open = new OpenSeatFactory().createSeat(1, 1, 1);

        Seat restoredFocus = roundTrip(focus);

        assertInstanceOf(FocusRoomSeat.class, restoredFocus);
        assertEquals("포커스룸", restoredFocus.getTypeName());
        assertEquals(focus.getStateName(), restoredFocus.getStateName());
        assertInstanceOf(StudyRoomSeat.class, roundTrip(study));
        assertEquals("오픈석", roundTrip(open).getTypeName());
    }

    @Test
    void aPlainSeatIsAnOpenSeatSoOlderSavedDataStillLoads() {
        assertEquals("오픈석", new Seat(1, 1, 1).getTypeName());
        assertFalse(new Seat(1, 1, 1) instanceof FocusRoomSeat);
    }

    private static Seat roundTrip(Seat seat) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(seat);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (Seat) in.readObject();
        }
    }
}
