package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeatStateTest {
    @Test
    void testLegalTransition() {
        Seat seat = new Seat(1, 1, 1);
        seat.reserve();
        assertTrue(seat.getState() instanceof ReservedState);
        seat.checkIn();
        assertTrue(seat.getState() instanceof OccupiedState);
        seat.checkOut();
        assertTrue(seat.getState() instanceof CleaningState);
        seat.clean();
        assertTrue(seat.getState() instanceof EmptyState);
    }

    @Test
    void testIllegalTransition() {
        Seat seat = new Seat(2, 1, 1);
        assertThrows(IllegalStateException.class, seat::checkIn);
    }

    @Test
    void testCancelOnlyReserved() {
        Seat seat = new Seat(3, 1, 1);
        assertThrows(IllegalStateException.class, seat::cancel);
        seat.reserve();
        seat.cancel();
        assertTrue(seat.isVacant());
    }

    @Test
    void testConstructorRejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new Seat(0, 1, 1));
    }
}
