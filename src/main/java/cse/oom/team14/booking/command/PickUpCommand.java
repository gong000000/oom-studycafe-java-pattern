package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;

public class PickUpCommand extends OrderCommand {
    public PickUpCommand(Order order) {
        super(order, "수령");
    }

    @Override
    protected void doExecute() {
        order.pickUp();
    }
}
