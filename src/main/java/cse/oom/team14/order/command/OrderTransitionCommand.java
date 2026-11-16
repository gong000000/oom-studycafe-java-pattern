package cse.oom.team14.order.command;

import cse.oom.team14.order.model.Order;
import java.util.function.Consumer;

public final class OrderTransitionCommand extends OrderCommand {
    private final Consumer<Order> action;

    OrderTransitionCommand(Order order, String label, Consumer<Order> action) {
        super(order, label);
        if (action == null) throw new IllegalArgumentException("action must not be null");
        this.action = action;
    }

    @Override
    protected void perform() {
        action.accept(order);
    }
}
