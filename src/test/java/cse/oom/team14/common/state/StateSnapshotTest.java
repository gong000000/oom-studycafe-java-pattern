package cse.oom.team14.common.state;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StateSnapshotTest {
    @Test
    void snapshotsAreEqualWhenTheyDescribeTheSameStatus() {
        Seat seat = new Seat(1, 1, 1);
        assertEquals(seat.snapshot(), seat.snapshot());
        seat.reserve();
        assertNotEquals(new Seat(2, 1, 1).snapshot(), seat.snapshot());
    }

    @Test
    void equalityDoesNotDependOnTheStateObjectIdentity() {
        Object stateA = new Object();
        Object stateB = new Object();
        assertEquals(new StateSnapshot<>(stateA, "OCCUPIED"), new StateSnapshot<>(stateB, "OCCUPIED"));
        assertNotEquals(new StateSnapshot<>(stateA, "OCCUPIED"), new StateSnapshot<>(stateA, "AWAY"));
    }

    @Test
    void restoreBringsBackTheSnapshotState() {
        Order order = new Order(1, "m1", "홍길동", Drink.AMERICANO);
        StateSnapshot<?> received = order.snapshot();
        order.startPreparing();
        assertNotEquals(received, order.snapshot());
        order.restore(order.snapshot());
        assertThrows(IllegalArgumentException.class, () -> order.restore(null));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(IllegalArgumentException.class, () -> new StateSnapshot<>(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> new StateSnapshot<>(new Object(), null));
    }
}
