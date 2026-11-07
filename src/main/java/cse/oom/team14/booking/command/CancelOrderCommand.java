package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;

public class CancelOrderCommand extends OrderCommand {
    public CancelOrderCommand(Order order) {
        super(order, "주문취소");
    }

    @Override
    protected void doExecute() {
        order.cancel();
    }
}
