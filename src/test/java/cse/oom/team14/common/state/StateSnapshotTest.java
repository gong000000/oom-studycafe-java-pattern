package cse.oom.team14.common.state;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.ReceivedState;
import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StateSnapshotTest {
    @Test
    void seatSnapshotsAreEqualWhenTheyDescribeTheSameStatus() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        assertEquals(seat.snapshot(), seat.snapshot());
        seat.reserve();
        assertNotEquals(OpenSeatFactory.INSTANCE.createSeat(2, 1, 1).snapshot(), seat.snapshot());
    }

    @Test
    void orderSnapshotRestoresTheCapturedState() {
        Order order = new Order(1, "m1", "홍길동", Drink.AMERICANO);
        Order.Snapshot received = order.snapshot();
        order.startPreparing();
        assertNotEquals(received, order.snapshot());

        order.restore(received);
        assertSame(ReceivedState.INSTANCE, order.getState());
    }

    @Test
    void seatSnapshotRestoresTheCapturedState() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Seat.Snapshot empty = seat.snapshot();
        seat.reserve();
        seat.checkIn();

        seat.restore(empty);
        assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void restoreRejectsNull() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Order order = new Order(1, "m1", "홍길동", Drink.AMERICANO);
        assertThrows(IllegalArgumentException.class, () -> seat.restore(null));
        assertThrows(IllegalArgumentException.class, () -> order.restore(null));
    }
}
