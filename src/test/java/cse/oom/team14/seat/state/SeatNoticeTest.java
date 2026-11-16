package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatNoticeTest {
    @Test
    void reservedSeatsAskForCheckIn() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        seat.reserve();

        assertEquals(SeatNotice.CHECK_IN_AVAILABLE, seat.getState().dueNotice().orElseThrow());
    }

    @Test
    void occupiedAndAwaySeatsAskForCheckoutReminder() {
        Seat occupied = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        occupied.reserve();
        occupied.checkIn();

        Seat away = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        away.reserve();
        away.checkIn();
        away.goOut();

        assertEquals(SeatNotice.CHECK_OUT_REMINDER, occupied.getState().dueNotice().orElseThrow());
        assertEquals(SeatNotice.CHECK_OUT_REMINDER, away.getState().dueNotice().orElseThrow());
    }

    @Test
    void emptyAndCleaningSeatsAskForNothing() {
        Seat empty = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);

        Seat cleaning = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        cleaning.reserve();
        cleaning.checkIn();
        cleaning.checkOut();

        assertTrue(empty.getState().dueNotice().isEmpty());
        assertTrue(cleaning.getState().dueNotice().isEmpty());
    }
}
