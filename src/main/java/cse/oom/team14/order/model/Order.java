package cse.oom.team14.order.model;

import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.ReceivedState;
import java.awt.Color;
import java.io.Serializable;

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

    public void startPreparing()  { state.startPreparing(this); }
    public void finishPreparing() { state.finishPreparing(this); }
    public void pickUp()          { state.pickUp(this); }
    public void cancel()          { state.cancel(this); }

    
    public void changeState(OrderState next) {
        if (next == null) throw new IllegalArgumentException("next state must not be null");
        this.state = next;
    }

    public OrderState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public Color getStateColor() { return state.getColor(); }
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
