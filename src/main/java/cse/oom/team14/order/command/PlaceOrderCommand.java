package cse.oom.team14.order.command;

import cse.oom.team14.common.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.common.state.StateSnapshot;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.model.OrderBook;
import java.util.Objects;

public final class PlaceOrderCommand extends AbstractCommand {
    private final OrderBook orderBook;
    private final Member member;
    private final Drink drink;
    private final int quantity;
    private Order order;
    private StateSnapshot<OrderState> afterExecute;

    public PlaceOrderCommand(OrderBook orderBook, Member member, Drink drink) {
        this(orderBook, member, drink, 1);
    }

    public PlaceOrderCommand(OrderBook orderBook, Member member, Drink drink, int quantity) {
        if (orderBook == null) throw new IllegalArgumentException("orderBook must not be null");
        if (member == null) throw new IllegalArgumentException("member must not be null");
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        this.orderBook = orderBook;
        this.member = member;
        this.drink = drink;
        this.quantity = quantity;
    }

    @Override
    protected void doExecute() {
        if (order == null) order = orderBook.createOrder(member, drink, quantity);
        orderBook.add(order);
        afterExecute = order.snapshot();
    }

    @Override
    protected void doUndo() {
        if (!Objects.equals(order.snapshot(), afterExecute)) {
            throw new IllegalStateException("이미 처리가 시작된 주문은 접수를 되돌릴 수 없습니다.");
        }
        orderBook.remove(order);
    }

    @Override
    public String getDescription() {
        String who = (member.getName() == null || member.getName().isBlank()) ? member.getMemberId() : member.getName();
        String what = (order == null) ? "주문 — " + drink.getLabel() : order.getDisplayName() + " — 주문";
        return what + " (" + who + ")";
    }
}
