package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.OrderState;

public abstract class OrderCommand extends StateCommand<OrderState> {
    protected final Order order;

    protected OrderCommand(Order order, String label) {
        super(label);
        if (order == null) throw new IllegalArgumentException("order must not be null");
        this.order = order;
    }

    @Override protected OrderState currentState() { return order.getState(); }
    @Override protected void restoreState(OrderState state) { order.changeState(state); }
    @Override protected String subject() { return order.getDisplayName(); }
}
