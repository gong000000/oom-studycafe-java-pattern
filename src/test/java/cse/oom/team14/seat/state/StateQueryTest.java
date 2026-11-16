package cse.oom.team14.seat.state;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateQueryTest {
    @Test
    void onlyTheEmptyStateSaysItIsEmpty() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        assertTrue(seat.isEmpty());
        seat.reserve();
        assertFalse(seat.isEmpty());
        seat.checkIn();
        assertFalse(seat.isEmpty());
        seat.reset();
        assertTrue(seat.isEmpty());
    }

    @Test
    void onlyTheReceivedStateSaysItIsReceived() {
        Order order = new Order(1, "m1", "홍길동", Drink.values()[0]);
        assertTrue(order.isReceived());
        order.startPreparing();
        assertFalse(order.isReceived());
    }
}
