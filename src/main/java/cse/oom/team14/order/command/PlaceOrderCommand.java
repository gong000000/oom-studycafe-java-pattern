package cse.oom.team14.order.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.option.OrderOption;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import java.util.Objects;
import java.util.Set;

/** 주문 생성·등록과 재고 차감을 하나의 Command로 처리한다. */
public final class PlaceOrderCommand extends AbstractCommand {
    private final OrderBook orderBook;
    private final Inventory inventory;
    private final Member member;
    private final Drink drink;
    private final int quantity;
    private final Set<OrderOption> options;
    private Order order;
    private Order.OrderMemento afterExecute;

    public PlaceOrderCommand(OrderBook orderBook, Inventory inventory, Member member, Drink drink) {
        this(orderBook, inventory, member, drink, 1, Set.of());
    }

    public PlaceOrderCommand(OrderBook orderBook, Inventory inventory, Member member, Drink drink, int quantity) {
        this(orderBook, inventory, member, drink, quantity, Set.of());
    }

    public PlaceOrderCommand(OrderBook orderBook, Inventory inventory, Member member, Drink drink,
                             int quantity, Set<OrderOption> options) {
        if (orderBook == null) throw new IllegalArgumentException("orderBook must not be null");
        if (inventory == null) throw new IllegalArgumentException("inventory must not be null");
        if (member == null) throw new IllegalArgumentException("member must not be null");
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        this.orderBook = orderBook;
        this.inventory = inventory;
        this.member = member;
        this.drink = drink;
        this.quantity = quantity;
        this.options = Set.copyOf(options == null ? Set.of() : options);
    }

    @Override
    protected void doExecute() {
        if (order == null) {
            order = orderBook.recordOrder(member, drink, quantity, options);
        } else {
            orderBook.add(order);
        }
        try {
            inventory.take(drink, quantity);
        } catch (RuntimeException failure) {
            orderBook.remove(order);
            throw failure;
        }
        afterExecute = order.snapshot();
    }

    @Override
    protected void doUndo() {
        if (!Objects.equals(order.snapshot(), afterExecute)) {
            throw new IllegalStateException("이미 처리가 시작된 주문은 접수를 되돌릴 수 없습니다.");
        }
        orderBook.remove(order);
        inventory.add(drink, quantity);
    }

    @Override
    public String getDescription() {
        String who = (member.getName() == null || member.getName().isBlank()) ? member.getMemberId() : member.getName();
        String what = (order == null) ? "주문 — " + drink.getLabel() : order.getDisplayName() + " — 주문";
        return what + " (" + who + ")";
    }
}
