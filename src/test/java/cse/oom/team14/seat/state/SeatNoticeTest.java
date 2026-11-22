package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatNoticeTest {
    @Test
    void reservedSeatsAskForCheckIn() {
        Seat seat = new OpenSeatFactory().createSeat(1, 1, 1);
        seat.reserve();

        assertEquals(SeatNotice.CHECK_IN_AVAILABLE, seat.dueNotice().orElseThrow());
    }

    @Test
    void occupiedAndAwaySeatsAskForCheckoutReminder() {
        Seat occupied = new OpenSeatFactory().createSeat(1, 1, 1);
        occupied.reserve();
        occupied.checkIn();

        Seat away = new OpenSeatFactory().createSeat(2, 1, 1);
        away.reserve();
        away.checkIn();
        away.goOut();

        assertEquals(SeatNotice.CHECK_OUT_REMINDER, occupied.dueNotice().orElseThrow());
        assertEquals(SeatNotice.CHECK_OUT_REMINDER, away.dueNotice().orElseThrow());
    }

    @Test
    void emptyAndCleaningSeatsAskForNothing() {
        Seat empty = new OpenSeatFactory().createSeat(1, 1, 1);

        Seat cleaning = new OpenSeatFactory().createSeat(2, 1, 1);
        cleaning.reserve();
        cleaning.checkIn();
        cleaning.checkOut();

        assertTrue(empty.dueNotice().isEmpty());
        assertTrue(cleaning.dueNotice().isEmpty());
    }
}
