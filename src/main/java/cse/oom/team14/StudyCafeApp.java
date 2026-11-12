package cse.oom.team14;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.common.singleton.DataManager;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountDecorator;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.ui.StudyCafeFrame;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import javax.swing.SwingUtilities;

public class StudyCafeApp {
    public static void main(String[] args) {
        ZoneId zone = ZoneId.of("Asia/Seoul");
        PriceList prices = StandardPriceList.standard();
        PricingService pricing = new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(prices),
                        new NightPricingPolicy(zone, LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
                new PeriodPassStrategy(prices)));
        CommandManager commands = new CommandManager();
        BookingService booking = new BookingService(pricing, commands, new ReservationBook());

        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame(DataManager.getInstance(), booking, commands,
                    prices, Clock.system(zone));
            frame.setSize(1080, 620);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
