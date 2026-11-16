package cse.oom.team14.order;

import cse.oom.team14.order.command.CancelOrderCommand;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.order.command.FinishPreparingCommand;
import cse.oom.team14.order.command.PickUpCommand;
import cse.oom.team14.order.command.PlaceOrderCommand;
import cse.oom.team14.order.command.StartPreparingCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class OrderService {
    private final OrderBook book;
    private final CommandManager commands;
    private final Supplier<Map<Drink, Integer>> stock;
    private final int lowStockThreshold;

    public OrderService(OrderBook book, CommandManager commands) {
        this(book, commands, Map::of, 0);
    }

    public OrderService(OrderBook book, CommandManager commands, Supplier<Map<Drink, Integer>> stock,
                        int lowStockThreshold) {
        if (book == null) throw new IllegalArgumentException("주문 목록이 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 관리자가 필요합니다.");
        this.book = book;
        this.commands = commands;
        this.stock = Objects.requireNonNull(stock);
        if (lowStockThreshold < 0) throw new IllegalArgumentException("재고 기준치는 음수일 수 없습니다.");
        this.lowStockThreshold = lowStockThreshold;
    }

    public void place(Member member, Drink drink)  { commands.execute(new PlaceOrderCommand(book, member, drink)); }
    public void place(Member member, Drink drink, int quantity) {
        commands.execute(new PlaceOrderCommand(book, member, drink, quantity));
    }
    public void startPreparing(Order order)        { commands.execute(new StartPreparingCommand(order)); }
    public void finishPreparing(Order order)       { commands.execute(new FinishPreparingCommand(order)); }
    public void pickUp(Order order)                { commands.execute(new PickUpCommand(order)); }
    public void cancel(Order order)                { commands.execute(new CancelOrderCommand(order)); }

    public List<Order> orders() { return book.getOrders(); }
    public Map<Drink, Integer> stock() { return stock.get(); }
    public int lowStockThreshold() { return lowStockThreshold; }
}
