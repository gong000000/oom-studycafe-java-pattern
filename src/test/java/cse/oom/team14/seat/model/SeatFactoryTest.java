package cse.oom.team14.seat.model;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
                return new Seat(seatNumber, floor, zone);
            }
        };

        assertEquals(12, factory.createDefaultLayout().size());
    }
}
