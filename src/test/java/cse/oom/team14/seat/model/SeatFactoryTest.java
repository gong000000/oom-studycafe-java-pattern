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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatFactoryTest {
    @Test
    void standardLayoutCreatesTheDefaultLayout() {
        List<Seat> seats = SeatLayout.standard().build();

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
                return new OpenSeat(seatNumber + 100, floor, zone);
            }
        };

        assertEquals(101, factory.createSeat(1, 1, 1).getSeatNumber());
    }

    @Test
    void theStandardLayoutIsBuiltThroughTheFactory() {
        SeatLayout layout = new SeatLayout(List.of(
                new SeatLayout.Slot(1, 1, 1, 12, new SeatFactory() {
                    @Override
                    public Seat createSeat(int seatNumber, int floor, int zone) {
                        return new OpenSeat(seatNumber + 100, floor, zone);
                    }
                })));

        List<Seat> seats = layout.build();

        assertEquals(12, seats.size());
        assertEquals(101, seats.get(0).getSeatNumber());
        assertEquals(112, seats.get(11).getSeatNumber());
    }

    @Test
    void eachConcreteFactoryCreatesItsOwnProduct() {
        assertEquals(OpenSeat.class, OpenSeatFactory.INSTANCE.createSeat(1, 1, 1).getClass());
        assertInstanceOf(FocusRoomSeat.class, FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(StudyRoomSeat.class, StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
    }

    @Test
    void seatTypeNamesFollowThePlan() {
        assertEquals("오픈석", OpenSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("포커스룸", FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("스터디룸", StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals(1, OpenSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(1, FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(4, StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
    }

    @Test
    void standardLayoutPlacesEachTypeWhereDocumented() {
        List<Seat> seats = SeatLayout.standard().build();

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
    void standardLayoutHasNoDuplicateSeatKeys() {
        Set<String> keys = new HashSet<>();
        for (Seat seat : SeatLayout.standard().build()) {
            assertTrue(keys.add(seat.getSeatKey()), seat.getSeatKey());
        }
    }

    @Test
    void layoutRejectsOverlappingSlots() {
        SeatLayout layout = new SeatLayout(List.of(
                new SeatLayout.Slot(1, 1, 1, 6, OpenSeatFactory.INSTANCE),
                new SeatLayout.Slot(1, 1, 5, 6, FocusRoomSeatFactory.INSTANCE)));

        assertThrows(IllegalStateException.class, layout::build);
    }

    @Test
    void layoutRejectsBadSlots() {
        assertThrows(IllegalArgumentException.class, () -> new SeatLayout(null));
        assertThrows(IllegalArgumentException.class, () -> new SeatLayout(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SeatLayout.Slot(1, 1, 6, 5, OpenSeatFactory.INSTANCE));
        assertThrows(IllegalArgumentException.class,
                () -> new SeatLayout.Slot(1, 1, 1, 2, null));
    }

    @Test
    void createSeatsBuildsAConsecutiveRange() {
        List<Seat> seats = StudyRoomSeatFactory.INSTANCE.createSeats(3, 5, 2, 1);

        assertEquals(3, seats.size());
        assertEquals(3, seats.get(0).getSeatNumber());
        assertEquals(5, seats.get(2).getSeatNumber());
        assertEquals(2, seats.get(0).getFloor());
        assertTrue(seats.stream().allMatch(s -> s instanceof StudyRoomSeat));
        assertThrows(IllegalArgumentException.class, () -> OpenSeatFactory.INSTANCE.createSeats(5, 3, 1, 1));
    }

    @Test
    void aNewSeatKindNeedsOnlyNewClasses() {
        class LoungeSeat extends Seat {
            private static final long serialVersionUID = 1L;
            LoungeSeat(int no, int floor, int zone) { super(no, floor, zone); }
            @Override public String getTypeName() { return "라운지석"; }
            @Override public int getCapacity() { return 1; }
            @Override public long getSurchargeWon() { return 0; }
        }
        SeatFactory loungeFactory = new SeatFactory() {
            @Override
            public Seat createSeat(int no, int floor, int zone) { return new LoungeSeat(no, floor, zone); }
        };

        List<Seat> seats = new SeatLayout(List.of(new SeatLayout.Slot(1, 1, 1, 12, loungeFactory))).build();

        assertEquals(12, seats.size());
        assertEquals("라운지석", seats.get(0).getTypeName());
    }

    @Test
    void seatKindSurvivesSerialization() throws Exception {
        Seat focus = FocusRoomSeatFactory.INSTANCE.createSeat(5, 1, 1);
        focus.reserve();
        Seat study = StudyRoomSeatFactory.INSTANCE.createSeat(7, 1, 2);
        Seat open = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);

        Seat restoredFocus = roundTrip(focus);

        assertInstanceOf(FocusRoomSeat.class, restoredFocus);
        assertEquals("포커스룸", restoredFocus.getTypeName());
        assertEquals(focus.getStateName(), restoredFocus.getStateName());
        assertInstanceOf(StudyRoomSeat.class, roundTrip(study));
        assertEquals("오픈석", roundTrip(open).getTypeName());
    }

    @Test
    void legacySeatRestoresAsOpenSeatWithPositionAndBookingState() throws Exception {
        Seat occupied = new Seat(3, 2, 2);
        occupied.reserve();
        occupied.checkIn();
        occupied.goOut();
        Seat cleaned = new Seat(4, 2, 2);
        cleaned.reserve();
        cleaned.checkIn();
        cleaned.checkOut();
        cleaned.clean("legacy-clean-key");

        Seat restoredOccupied = assertInstanceOf(OpenSeat.class, roundTrip(occupied));
        Seat restoredCleaned = assertInstanceOf(OpenSeat.class, roundTrip(cleaned));
        assertEquals(occupied.getSeatKey(), restoredOccupied.getSeatKey());
        assertEquals(occupied.bookingSnapshot(), restoredOccupied.bookingSnapshot());
        assertEquals(cleaned.getSeatKey(), restoredCleaned.getSeatKey());
        assertEquals(cleaned.bookingSnapshot(), restoredCleaned.bookingSnapshot());
    }

    @Test
    void openSeatIsTheDefaultConcreteProduct() {
        assertEquals("오픈석", new OpenSeat(1, 1, 1).getTypeName());
        assertInstanceOf(Seat.class, new OpenSeat(1, 1, 1));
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
