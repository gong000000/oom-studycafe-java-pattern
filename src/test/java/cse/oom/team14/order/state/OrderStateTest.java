package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderStateTest {
    private Order newOrder() {
        return new Order(1, "m1", "홍길동", Drink.AMERICANO);
    }

    @Test
    void normalLifecycle() {
        Order o = newOrder();
        assertTrue(o.getState() instanceof ReceivedState);
        o.startPreparing();
        assertTrue(o.getState() instanceof PreparingState);
        o.finishPreparing();
        assertTrue(o.getState() instanceof ReadyState);
        o.pickUp();
        assertTrue(o.getState() instanceof PickedUpState);
    }

    @Test
    void cancelOnlyWhileReceived() {
        Order o = newOrder();
        o.cancel();
        assertTrue(o.getState() instanceof CanceledState);

        Order preparing = newOrder();
        preparing.startPreparing();
        assertThrows(IllegalStateException.class, preparing::cancel);

        Order ready = newOrder();
        ready.startPreparing();
        ready.finishPreparing();
        assertThrows(IllegalStateException.class, ready::cancel);
    }

    @Test
    void cannotSkipSteps() {
        Order o = newOrder();
        assertThrows(IllegalStateException.class, o::finishPreparing);
        assertThrows(IllegalStateException.class, o::pickUp);
        o.startPreparing();
        assertThrows(IllegalStateException.class, o::startPreparing);
        assertThrows(IllegalStateException.class, o::pickUp);
        assertTrue(o.getState() instanceof PreparingState);
    }

    @Test
    void finishedStatesRejectEverything() {
        Order picked = newOrder();
        picked.startPreparing(); picked.finishPreparing(); picked.pickUp();
        assertThrows(IllegalStateException.class, picked::startPreparing);
        assertThrows(IllegalStateException.class, picked::finishPreparing);
        assertThrows(IllegalStateException.class, picked::pickUp);
        assertThrows(IllegalStateException.class, picked::cancel);

        Order canceled = newOrder();
        canceled.cancel();
        assertThrows(IllegalStateException.class, canceled::startPreparing);
        assertThrows(IllegalStateException.class, canceled::finishPreparing);
        assertThrows(IllegalStateException.class, canceled::pickUp);
        assertThrows(IllegalStateException.class, canceled::cancel);
    }

    @Test
    void readyRejectsRepeatedActions() {
        Order o = newOrder();
        o.startPreparing(); o.finishPreparing();
        assertThrows(IllegalStateException.class, o::startPreparing);
        assertThrows(IllegalStateException.class, o::finishPreparing);
    }

    @Test
    void statesAreSharedInstances() {
        Order a = newOrder();
        Order b = new Order(2, "m2", "김철수", Drink.LATTE);
        assertSame(a.getState(), b.getState());
        assertSame(ReceivedState.INSTANCE, a.getState());
        a.startPreparing();
        b.startPreparing();
        assertSame(PreparingState.INSTANCE, a.getState());
        assertSame(a.getState(), b.getState());
    }

    @Test
    void receivedStatusTracksCancellation() {
        Order o = newOrder();
        assertTrue(o.isReceived());
        o.cancel();
        assertFalse(o.isReceived());
    }

    @Test
    void deserializationKeepsSharedInstance() throws Exception {
        Order o = newOrder();
        o.startPreparing();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(o);
        }
        Order restored;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            restored = (Order) ois.readObject();
        }
        assertSame(PreparingState.INSTANCE, restored.getState());
        assertEquals(Drink.AMERICANO, restored.getDrink());
        restored.finishPreparing();
        assertSame(ReadyState.INSTANCE, restored.getState());
    }

    @Test
    void orderConstructorValidates() {
        assertThrows(IllegalArgumentException.class, () -> new Order(0, "m1", "a", Drink.LATTE));
        assertThrows(IllegalArgumentException.class, () -> new Order(1, " ", "a", Drink.LATTE));
        assertThrows(IllegalArgumentException.class, () -> new Order(1, "m1", "a", null));
        assertThrows(IllegalArgumentException.class, () -> newOrder().restore(null));
    }

    @Test
    void blankMemberNameFallsBackToId() {
        assertEquals("m1", new Order(1, "m1", null, Drink.LATTE).getMemberName());
        assertEquals("주문 #1 아메리카노", newOrder().getDisplayName());
        assertEquals(3000, newOrder().getPrice());
    }

    @Test
    void illegalTransitionMessageNamesTheCurrentState() {
        Order o = newOrder();
        IllegalStateException e = assertThrows(IllegalStateException.class, o::pickUp);
        assertTrue(e.getMessage().contains("접수"));
        assertTrue(e.getMessage().contains("수령"));
    }

    @Test
    void everyStateAllowsExactlyItsOwnOperations() {
        record Expected(OrderState state, java.util.Set<OrderOperation> operations) { }
        java.util.List<Expected> cases = java.util.List.of(
                new Expected(ReceivedState.INSTANCE, java.util.Set.of(
                        OrderOperation.START_PREPARING, OrderOperation.CANCEL)),
                new Expected(PreparingState.INSTANCE, java.util.Set.of(OrderOperation.FINISH_PREPARING)),
                new Expected(ReadyState.INSTANCE, java.util.Set.of(OrderOperation.PICK_UP)),
                new Expected(PickedUpState.INSTANCE, java.util.Set.of()),
                new Expected(CanceledState.INSTANCE, java.util.Set.of()));
        for (Expected expected : cases) {
            for (OrderOperation operation : OrderOperation.values()) {
                assertEquals(expected.operations().contains(operation), expected.state().allows(operation),
                        expected.state().status() + " " + operation);
            }
        }
    }

    @Test
    void everyStateAllowsExactlyItsOwnTransitions() {
        int[] allowed = {2, 1, 1, 0, 0};
        OrderState[] states = {ReceivedState.INSTANCE, PreparingState.INSTANCE, ReadyState.INSTANCE,
                PickedUpState.INSTANCE, CanceledState.INSTANCE};
        for (int i = 0; i < states.length; i++) {
            int ok = 0;
            for (int action = 0; action < 4; action++) ok += tryAction(states[i], action) ? 1 : 0;
            assertEquals(allowed[i], ok);
        }
    }

    private boolean tryAction(OrderState state, int action) {
        try {
            switch (action) {
                case 0 -> state.startPreparing();
                case 1 -> state.finishPreparing();
                case 2 -> state.pickUp();
                default -> state.cancel();
            }
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
