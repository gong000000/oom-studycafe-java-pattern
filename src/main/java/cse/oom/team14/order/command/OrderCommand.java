package cse.oom.team14.order.command;

import cse.oom.team14.common.command.SnapshotCommand;
import cse.oom.team14.order.model.Order;

public abstract class OrderCommand extends SnapshotCommand<Order.Snapshot> {
    protected final Order order;

    protected OrderCommand(Order order, String label) {
        super(label);
        if (order == null) throw new IllegalArgumentException("order must not be null");
        this.order = order;
    }

    @Override protected Order.Snapshot currentState() { return order.snapshot(); }
    @Override protected void restoreState(Order.Snapshot snapshot) { order.restore(snapshot); }
    @Override protected String subject() { return order.getDisplayName(); }
}
