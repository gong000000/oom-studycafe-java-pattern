package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;

public class StartPreparingCommand extends OrderCommand {
    public StartPreparingCommand(Order order) {
        super(order, "제조시작");
    }

    @Override
    protected void doExecute() {
        order.startPreparing();
    }
}
