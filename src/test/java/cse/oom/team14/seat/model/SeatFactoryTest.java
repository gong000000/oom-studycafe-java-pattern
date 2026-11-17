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

        assertEquals(46, seats.size());
        assertEquals(1, seats.get(0).getSeatNumber());
        assertEquals(1, seats.get(0).getZone());
        assertEquals(1, seats.get(0).getFloor());
        assertEquals(4, seats.get(45).getSeatNumber());
        assertEquals(3, seats.get(45).getZone());
        assertEquals(3, seats.get(45).getFloor());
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
        assertInstanceOf(MeetingRoomSeat.class, MeetingRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(LoungeSeat.class, LoungeSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(PhoneBoothSeat.class, PhoneBoothSeatFactory.INSTANCE.createSeat(1, 1, 1));
    }

    @Test
    void seatTypeNamesFollowThePlan() {
        assertEquals("오픈석", OpenSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("포커스룸", FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("스터디룸", StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("회의실", MeetingRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("라운지석", LoungeSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals("전화부스", PhoneBoothSeatFactory.INSTANCE.createSeat(1, 1, 1).getTypeName());
        assertEquals(1, OpenSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(1, FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(4, StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(6, MeetingRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(2, LoungeSeatFactory.INSTANCE.createSeat(1, 1, 1).getCapacity());
        assertEquals(3_000, MeetingRoomSeatFactory.INSTANCE.createSeat(1, 1, 1).getSurchargeWon());
        assertEquals(500, PhoneBoothSeatFactory.INSTANCE.createSeat(1, 1, 1).getSurchargeWon());
    }

    @Test
    void standardLayoutPlacesEachTypeWhereDocumented() {
        List<Seat> seats = SeatLayout.standard().build();

        assertSeat(seats, "1F/A/1", "오픈석");
        assertSeat(seats, "1F/A/5", "포커스룸");
        assertSeat(seats, "1F/B/7", "스터디룸");
        assertSeat(seats, "2F/A/1", "오픈석");
        assertSeat(seats, "2F/B/1", "스터디룸");
        assertSeat(seats, "3F/A/1", "회의실");
        assertSeat(seats, "3F/A/3", "포커스룸");
        assertSeat(seats, "3F/B/1", "오픈석");
        assertSeat(seats, "2F/C/1", "라운지석");
        assertSeat(seats, "3F/C/1", "전화부스");
        assertTrue(seats.stream().allMatch(Seat::isEmpty));
    }

    private static void assertSeat(List<Seat> seats, String key, String typeName) {
        Seat seat = seats.stream().filter(candidate -> candidate.getSeatKey().equals(key))
                .findFirst().orElseThrow();
        assertEquals(typeName, seat.getTypeName(), key);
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
        class CustomSeat extends Seat {
            private static final long serialVersionUID = 1L;
            CustomSeat(int no, int floor, int zone) { super(no, floor, zone); }
            @Override public String getTypeName() { return "야외석"; }
            @Override public int getCapacity() { return 1; }
            @Override public long getSurchargeWon() { return 0; }
        }
        SeatFactory customFactory = new SeatFactory() {
            @Override
            public Seat createSeat(int no, int floor, int zone) { return new CustomSeat(no, floor, zone); }
        };

        List<Seat> seats = new SeatLayout(List.of(new SeatLayout.Slot(1, 1, 1, 12, customFactory))).build();

        assertEquals(12, seats.size());
        assertEquals("야외석", seats.get(0).getTypeName());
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
