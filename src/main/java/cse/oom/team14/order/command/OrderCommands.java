package cse.oom.team14.order.command;

import cse.oom.team14.common.command.Command;
import cse.oom.team14.common.command.MacroCommand;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.Order;
import java.util.ArrayList;
import java.util.List;

public final class OrderCommands {
    private OrderCommands() { }

    public static Command startPreparing(Order order)  { return new OrderTransitionCommand(order, "제조시작", Order::startPreparing); }
    public static Command finishPreparing(Order order) { return new OrderTransitionCommand(order, "제조완료", Order::finishPreparing); }
    public static Command pickUp(Order order)          { return new OrderTransitionCommand(order, "수령", Order::pickUp); }

    public static Command cancel(Order order, Inventory inventory) {
        if (order == null) throw new IllegalArgumentException("order must not be null");
        if (inventory == null) throw new IllegalArgumentException("inventory must not be null");
        List<Command> parts = new ArrayList<>();
        parts.add(new OrderTransitionCommand(order, "주문취소", Order::cancel));
        if (order.stockEventKey() != null) {
            parts.add(new AddStockCommand(inventory, order.getDrink(), order.getQuantity()));
        }
        return new MacroCommand(order.getDisplayName() + " — 주문취소", parts);
    }
}
