package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatResetTransitionTest {
    @Test
    void resetReturnsEverySeatStateToEmpty() {
        assertReset(seat());
        assertReset(seat(Seat::reserve));
        assertReset(seat(Seat::reserve, Seat::checkIn));
        assertReset(seat(Seat::reserve, Seat::checkIn, Seat::goOut));
        assertReset(seat(Seat::reserve, Seat::checkIn, Seat::checkOut));

        Seat cleaned = seat(Seat::reserve, Seat::checkIn, Seat::checkOut);
        cleaned.clean("clean-key");
        assertReset(cleaned);
    }

    private static Seat seat() {
        return OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
    }

    private static Seat seat(SeatAction... actions) {
        Seat seat = seat();
        for (SeatAction action : actions) action.accept(seat);
        return seat;
    }

    private static void assertReset(Seat seat) {
        seat.reset();
        assertSame(EmptyState.INSTANCE, seat.getState());
        assertTrue(seat.isEmpty());
        assertNull(seat.readyAfterCleanKey());
    }

    @FunctionalInterface
    private interface SeatAction {
        void accept(Seat seat);
    }
}
