package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;

public class FinishPreparingCommand extends OrderCommand {
    public FinishPreparingCommand(Order order) {
        super(order, "제조완료");
    }

    @Override
    protected void doExecute() {
        order.finishPreparing();
    }
}
