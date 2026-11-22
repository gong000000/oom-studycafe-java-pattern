package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import cse.oom.team14.seat.model.SeatFactories;

class SeatNoticeTest {
    @Test
    void reservedSeatsAskForCheckIn() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        seat.reserve();

        assertEquals(SeatNotice.CHECK_IN_AVAILABLE, seat.dueNotice().orElseThrow());
    }

    @Test
    void occupiedAndAwaySeatsAskForCheckoutReminder() {
        Seat occupied = SeatFactories.open().createSeat(1, 1, 1);
        occupied.reserve();
        occupied.checkIn();

        Seat away = SeatFactories.open().createSeat(2, 1, 1);
        away.reserve();
        away.checkIn();
        away.goOut();

        assertEquals(SeatNotice.CHECK_OUT_REMINDER, occupied.dueNotice().orElseThrow());
        assertEquals(SeatNotice.CHECK_OUT_REMINDER, away.dueNotice().orElseThrow());
    }

    @Test
    void emptyAndCleaningSeatsAskForNothing() {
        Seat empty = SeatFactories.open().createSeat(1, 1, 1);

        Seat cleaning = SeatFactories.open().createSeat(2, 1, 1);
        cleaning.reserve();
        cleaning.checkIn();
        cleaning.checkOut();

        assertTrue(empty.dueNotice().isEmpty());
        assertTrue(cleaning.dueNotice().isEmpty());
    }
}
