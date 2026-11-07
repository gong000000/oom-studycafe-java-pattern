package cse.oom.team14.booking.command;

import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.order.state.ReceivedState;

public class PlaceOrderCommand implements Command {
    private final OrderBook orderBook;
    private final Order order;
    private boolean executed;

    public PlaceOrderCommand(OrderBook orderBook, Order order) {
        if (orderBook == null) throw new IllegalArgumentException("orderBook must not be null");
        if (order == null) throw new IllegalArgumentException("order must not be null");
        this.orderBook = orderBook;
        this.order = order;
    }

    @Override
    public void execute() {
        if (executed) throw new IllegalStateException("이미 실행된 명령입니다.");
        orderBook.add(order);
        executed = true;
    }

    @Override
    public void undo() {
        if (!executed) throw new IllegalStateException("실행되지 않았거나 이미 되돌린 명령입니다.");
        if (order.getState() != ReceivedState.INSTANCE) {
            throw new IllegalStateException("이미 처리가 시작된 주문은 접수를 되돌릴 수 없습니다.");
        }
        orderBook.remove(order);
        executed = false;
    }

    @Override
    public String getDescription() {
        return order.getDisplayName() + " — 주문 (" + order.getMemberName() + ")";
    }
}
