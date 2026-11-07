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

    @Test
    void awayAndBackTransition() {
        Seat seat = new Seat(4, 1, 1);
        seat.reserve();
        seat.checkIn();
        seat.goOut();
        assertTrue(seat.getState() instanceof AwayState);
        seat.back();
        assertTrue(seat.getState() instanceof OccupiedState);
    }

    @Test
    void cancelledReservationCanBeReserved() {
        Seat seat = new Seat(5, 1, 1);
        seat.reserve();
        seat.cancel();
        seat.reserve();
        assertTrue(seat.getState() instanceof ReservedState);
    }

    @Test
    void awayStateRejectsEverythingExceptBack() {
        Seat seat = new Seat(6, 1, 1);
        seat.reserve(); seat.checkIn(); seat.goOut();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::cancel);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::checkOut);
        assertThrows(IllegalStateException.class, seat::goOut);
        assertThrows(IllegalStateException.class, seat::clean);
        assertTrue(seat.getState() instanceof AwayState);
    }

    @Test
    void cleaningStateOnlyAllowsClean() {
        Seat seat = new Seat(7, 1, 1);
        seat.reserve(); seat.checkIn(); seat.checkOut();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::goOut);
        assertThrows(IllegalStateException.class, seat::back);
        assertThrows(IllegalStateException.class, seat::checkOut);
        seat.clean();
        assertTrue(seat.isVacant());
    }

    @Test
    void occupiedAndReservedRejectInvalidActions() {
        Seat seat = new Seat(8, 1, 1);
        seat.reserve();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::checkOut);
        assertThrows(IllegalStateException.class, seat::goOut);
        seat.checkIn();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::cancel);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::back);
        assertThrows(IllegalStateException.class, seat::clean);
    }

    @Test
    void onlyEmptyStateIsVacant() {
        Seat seat = new Seat(9, 1, 1);
        assertTrue(seat.isVacant());
        seat.reserve();   assertFalse(seat.isVacant());
        seat.checkIn();   assertFalse(seat.isVacant());
        seat.goOut();     assertFalse(seat.isVacant());
        seat.back();
        seat.checkOut();  assertFalse(seat.isVacant());
        seat.clean();     assertTrue(seat.isVacant());
    }

    @Test
    void changeStateRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new Seat(1, 1, 1).changeState(null));
    }

    @Test
    void seatStatesAreSharedFlyweights() {
        Seat a = new Seat(1, 1, 1);
        Seat b = new Seat(2, 1, 1);
        assertSame(EmptyState.INSTANCE, a.getState());
        assertSame(a.getState(), b.getState());
        a.reserve();
        b.reserve();
        assertSame(ReservedState.INSTANCE, a.getState());
        assertSame(a.getState(), b.getState());
        a.checkIn();
        assertSame(OccupiedState.INSTANCE, a.getState());
        a.goOut();
        assertSame(AwayState.INSTANCE, a.getState());
        a.back();
        a.checkOut();
        assertSame(CleaningState.INSTANCE, a.getState());
        a.clean();
        assertSame(EmptyState.INSTANCE, a.getState());
    }
}
