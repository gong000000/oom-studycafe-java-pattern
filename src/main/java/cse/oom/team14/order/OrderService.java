package cse.oom.team14.order;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.command.OrderCommands;
import cse.oom.team14.order.command.PlaceOrderCommand;
import cse.oom.team14.option.OrderOption;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 음료 주문·상태 전이·재고 서비스를 제공한다. */
public final class OrderService {
    private final OrderBook book;
    private final CommandExecutor commands;
    private final Inventory inventory;
    private final int lowStockThreshold;

    public OrderService(OrderBook book, CommandExecutor commands, Inventory inventory, int lowStockThreshold) {
        if (book == null) throw new IllegalArgumentException("주문 목록이 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (inventory == null) throw new IllegalArgumentException("재고가 필요합니다.");
        if (lowStockThreshold < 0) throw new IllegalArgumentException("재고 기준치는 음수일 수 없습니다.");
        this.book = book;
        this.commands = commands;
        this.inventory = inventory;
        this.lowStockThreshold = lowStockThreshold;
    }

    public void place(Member member, Drink drink) {
        commands.execute(new PlaceOrderCommand(book, inventory, member, drink));
    }

    public void place(Member member, Drink drink, int quantity) {
        place(member, drink, quantity, Set.of());
    }

    public void place(Member member, Drink drink, int quantity, Set<OrderOption> options) {
        commands.execute(new PlaceOrderCommand(book, inventory, member, drink, quantity, options));
    }

    public void startPreparing(Order order) {
        commands.execute(OrderCommands.startPreparing(order));
    }

    public void finishPreparing(Order order) {
        commands.execute(OrderCommands.finishPreparing(order));
    }

    public void pickUp(Order order) {
        commands.execute(OrderCommands.pickUp(order));
    }

    public void cancel(Order order) {
        commands.execute(OrderCommands.cancel(order, inventory));
    }

    public List<Order> orders() { return book.getOrders(); }
    public Map<Drink, Integer> stock() { return inventory.snapshot(); }
    public int lowStockThreshold() { return lowStockThreshold; }
}
