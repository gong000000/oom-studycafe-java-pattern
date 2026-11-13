package cse.oom.team14;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.common.command.CommandFileLogger;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.common.singleton.DataManager;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountDecorator;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.seat.model.SeatFactory;
import cse.oom.team14.seat.model.StandardSeatFactory;
import cse.oom.team14.ui.StudyCafeFrame;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import javax.swing.SwingUtilities;

public class StudyCafeApp {
    public static void main(String[] args) {
        DataStore store = DataManager.getInstance();
        SeatFactory seatFactory = new StandardSeatFactory();
        CafeSession cafe = CafeSession.open(store, seatFactory);

        ZoneId zone = ZoneId.of("Asia/Seoul");
        PriceList prices = StandardPriceList.standard();
        PricingService pricing = new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(prices),
                        new NightPricingPolicy(zone, LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
                new PeriodPassStrategy(prices)));
        CommandManager commands = new CommandManager();
        commands.addListener(new CommandFileLogger(store));
        BookingService booking = new BookingService(pricing, commands, cafe.reservations(), Clock.system(zone));
        OrderService orders = new OrderService(cafe.orders(), commands);

        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame(cafe, booking, commands, orders, prices);
            frame.setSize(1080, 620);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
