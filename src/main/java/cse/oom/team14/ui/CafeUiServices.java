package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.core.command.CommandBus;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.StockService;
import cse.oom.team14.pricing.PriceList;
import java.util.Objects;

public record CafeUiServices(CafeSession cafe, BookingService booking, CommandBus commands,
                             OrderService orders, StockService stock, MemberService members,
                             PriceList prices, NotificationRegistry notifications) {
    public CafeUiServices {
        Objects.requireNonNull(cafe, "cafe");
        Objects.requireNonNull(booking, "booking");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(orders, "orders");
        Objects.requireNonNull(stock, "stock");
        Objects.requireNonNull(members, "members");
        Objects.requireNonNull(prices, "prices");
        Objects.requireNonNull(notifications, "notifications");
    }
}
