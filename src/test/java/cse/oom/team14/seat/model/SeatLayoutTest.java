package cse.oom.team14.seat.model;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatLayoutTest {
    @Test
    void standardLayoutBuildsAllFloorsWithDocumentedTypes() {
        List<Seat> seats = SeatLayout.standard().build();

        assertEquals(46, seats.size());
        assertEquals("오픈석", seats.get(0).getTypeName());
        assertEquals("포커스룸", seats.get(4).getTypeName());
        assertEquals("포커스룸", seats.get(5).getTypeName());
        assertEquals("스터디룸", seats.get(6).getTypeName());
        assertEquals("스터디룸", seats.get(7).getTypeName());
        assertEquals("오픈석", seats.get(11).getTypeName());
        assertEquals("스터디룸", seats.get(20).getTypeName());
        assertEquals("라운지석", seats.get(24).getTypeName());
        assertEquals("회의실", seats.get(28).getTypeName());
        assertEquals("포커스룸", seats.get(30).getTypeName());
        assertEquals("오픈석", seats.get(34).getTypeName());
        assertEquals("전화부스", seats.get(42).getTypeName());
    }

    @Test
    void examLayoutAddsExtraFocusRooms() {
        List<Seat> seats = SeatLayout.exam().build();

        assertEquals(48, seats.size());
        assertEquals("포커스룸", seats.get(12).getTypeName());
        assertEquals("포커스룸", seats.get(35).getTypeName());
    }

    @Test
    void customLayoutUsesOnlyItsOwnSlots() {
        SeatLayout layout = new SeatLayout(List.of(
                new SeatLayout.Slot(2, 1, 1, 2, OpenSeatFactory.INSTANCE)));

        List<Seat> seats = layout.build();

        assertEquals(2, seats.size());
        assertEquals(2, seats.get(0).getFloor());
        assertTrue(seats.stream().allMatch(Seat::isEmpty));
    }

    @Test
    void overlappingSlotsFailOnBuild() {
        SeatLayout layout = new SeatLayout(List.of(
                new SeatLayout.Slot(1, 1, 1, 3, OpenSeatFactory.INSTANCE),
                new SeatLayout.Slot(1, 1, 3, 4, OpenSeatFactory.INSTANCE)));

        assertThrows(IllegalStateException.class, layout::build);
    }
}
