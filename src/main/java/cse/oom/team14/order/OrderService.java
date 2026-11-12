package cse.oom.team14.order;

import cse.oom.team14.booking.command.CancelOrderCommand;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.FinishPreparingCommand;
import cse.oom.team14.booking.command.PickUpCommand;
import cse.oom.team14.booking.command.PlaceOrderCommand;
import cse.oom.team14.booking.command.StartPreparingCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import java.util.List;

public final class OrderService {
    private final OrderBook book;
    private final CommandManager commands;

    public OrderService(OrderBook book, CommandManager commands) {
        if (book == null) throw new IllegalArgumentException("주문 목록이 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 관리자가 필요합니다.");
        this.book = book;
        this.commands = commands;
    }

    public void place(Member member, Drink drink)  { commands.execute(new PlaceOrderCommand(book, member, drink)); }
    public void startPreparing(Order order)        { commands.execute(new StartPreparingCommand(order)); }
    public void finishPreparing(Order order)       { commands.execute(new FinishPreparingCommand(order)); }
    public void pickUp(Order order)                { commands.execute(new PickUpCommand(order)); }
    public void cancel(Order order)                { commands.execute(new CancelOrderCommand(order)); }

    public List<Order> orders() { return book.getOrders(); }
}
