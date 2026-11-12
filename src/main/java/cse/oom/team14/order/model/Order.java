package cse.oom.team14.order.model;

import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.order.state.ReceivedState;
import java.io.Serializable;
import java.util.Objects;

public class Order implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int orderId;
    private final String memberId;
    private final String memberName;
    private final Drink drink;
    private OrderState state;

    public Order(int orderId, String memberId, String memberName, Drink drink) {
        if (orderId <= 0) throw new IllegalArgumentException("orderId must be positive");
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("memberId");
        if (drink == null) throw new IllegalArgumentException("drink");
        this.orderId = orderId;
        this.memberId = memberId;
        this.memberName = (memberName == null || memberName.isBlank()) ? memberId : memberName;
        this.drink = drink;
        this.state = ReceivedState.INSTANCE;
    }

    public void startPreparing()  { state = state.startPreparing(); }
    public void finishPreparing() { state = state.finishPreparing(); }
    public void pickUp()          { state = state.pickUp(); }
    public void cancel()          { state = state.cancel(); }

    public static final class Snapshot {
        private final OrderState state;

        private Snapshot(OrderState state) {
            this.state = state;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Snapshot snapshot
                    && Objects.equals(snapshot.state, state);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(state);
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(state);
    }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        this.state = snapshot.state;
    }

    public boolean isReceived() { return state.status() == OrderStatus.RECEIVED; }
    public OrderState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public int getOrderId() { return orderId; }
    public String getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Drink getDrink() { return drink; }
    public int getPrice() { return drink.getPrice(); }

    public String getDisplayName() {
        return "주문 #" + orderId + " " + drink.getLabel();
    }

    @Override
    public String toString() {
        return "Order[id=" + orderId + ", member=" + memberId + ", drink=" + drink.name()
                + ", state=" + state.getName() + "]";
    }
}
