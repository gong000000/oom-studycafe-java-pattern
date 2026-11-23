package cse.oom.team14.order.command;

import cse.oom.team14.core.command.SnapshotCommand;
import cse.oom.team14.order.model.Order;

public abstract class OrderCommand extends SnapshotCommand<Order.OrderMemento> {
    protected final Order order;

    protected OrderCommand(Order order, String label) {
        super(label);
        if (order == null) throw new IllegalArgumentException("order must not be null");
        this.order = order;
    }

    @Override protected Order.OrderMemento currentState() { return order.snapshot(); }
    @Override protected void restoreState(Order.OrderMemento snapshot) { order.restore(snapshot); }
    @Override protected String subject() { return order.getDisplayName(); }
}
