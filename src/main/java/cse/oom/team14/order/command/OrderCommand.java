package cse.oom.team14.order.command;

import cse.oom.team14.core.command.SnapshotCommand;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.OrderState;

public abstract class OrderCommand extends SnapshotCommand<OrderState> {
    protected final Order order;

    protected OrderCommand(Order order, String label) {
        super(label);
        if (order == null) throw new IllegalArgumentException("order must not be null");
        this.order = order;
    }

    @Override protected OrderState currentState() { return order.snapshot(); }
    @Override protected void restoreState(OrderState snapshot) { order.restore(snapshot); }
    @Override protected String subject() { return order.getDisplayName(); }
}
