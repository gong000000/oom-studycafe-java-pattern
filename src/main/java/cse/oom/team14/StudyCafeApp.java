package cse.oom.team14;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.common.CafeConfig;
import cse.oom.team14.common.CafeOperations;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.common.DataStoreRegistry;
import cse.oom.team14.common.CommandFileLogger;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.common.StockLedger;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.NotificationService;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.StockService;
import cse.oom.team14.pricing.HappyHourPricingPolicy;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.PricingStrategy;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TimeDiscountDecorator;
import cse.oom.team14.pricing.WeekendPricingPolicy;
import cse.oom.team14.seat.model.SeatLayout;
import cse.oom.team14.ui.StudyCafeFrame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class StudyCafeApp {
    private static final Logger LOG = Logger.getLogger(StudyCafeApp.class.getName());

    public static void main(String[] args) {
        try {
            start();
        } catch (IOException | RuntimeException ex) {
            LOG.log(Level.SEVERE, "스터디카페 시작 실패", ex);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, ex.getMessage(),
                    "스터디카페 시작 실패", JOptionPane.ERROR_MESSAGE));
        }
    }

    private static void start() throws IOException {
        CafeConfig config = CafeConfig.getInstance();
        DataStore store = new DataStoreRegistry().open(config.dataDir());
        SeatLayout layout = config.seatLayout();
        int lowStockThreshold = config.lowStockThreshold();
        CafeSession cafe = CafeSession.open(store, layout, config.initialStock());
        provisionAdministrator(cafe);

        ZoneId zone = config.zone();
        Clock clock = Clock.system(zone);
        PriceList prices = StandardPriceList.standard();
        PricingStrategy hourly = new TimeDiscountDecorator(
                new TimeDiscountDecorator(
                        new TimeDiscountDecorator(new HourlyStrategy(prices),
                                new NightPricingPolicy(zone, LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
                        new WeekendPricingPolicy(zone, 10)),
                new HappyHourPricingPolicy(zone, LocalTime.of(14, 0), LocalTime.of(17, 0), 15));
        PricingService pricing = new PricingService(List.of(hourly, new PeriodPassStrategy(prices)));
        NotificationSubject subject = new NotificationSubject();
        CafeOperations operations = new CafeOperations(cafe, subject, clock,
                new NotificationService(), new StockLedger(lowStockThreshold));
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        commands.addListener(new CommandFileLogger(store));
        ReservationPolicy reservationPolicy = new ReservationPolicy(cafe.reservations(), clock);
        BookingService booking = new BookingService(pricing, commands, cafe.reservations(), clock, reservationPolicy);
        OrderService orders = new OrderService(cafe.orders(), commands, cafe.inventory(), lowStockThreshold);
        StockService stock = new StockService(cafe.inventory(), commands);
        MemberService memberService = new MemberService(cafe.members());

        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame(cafe, booking, commands, orders, stock, operations, memberService, prices, subject);
            frame.setSize(1080, 620);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            scheduleNotifications(frame, operations);
        });
    }

    private static void provisionAdministrator(CafeSession cafe) throws IOException {
        String id = System.getenv("STUDYCAFE_ADMIN_ID");
        String configuredPassword = System.getenv("STUDYCAFE_ADMIN_PASSWORD");
        if (id == null && configuredPassword == null) return;
        if (id == null || id.isBlank() || configuredPassword == null || configuredPassword.isBlank()) {
            throw new IllegalArgumentException("관리자 초기 등록에는 ID와 비밀번호가 모두 필요합니다.");
        }
        char[] password = configuredPassword.toCharArray();
        try {
            if (cafe.members().bootstrapAdministrator(id.trim(), password).isPresent()) cafe.save();
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static void scheduleNotifications(StudyCafeFrame frame, CafeOperations operations) {
        var scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "studycafe-notifications");
            thread.setDaemon(true);
            return thread;
        });
        AtomicBoolean queued = new AtomicBoolean();
        AtomicBoolean failed = new AtomicBoolean();
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { scheduler.shutdownNow(); }
            @Override public void windowClosed(WindowEvent event) { scheduler.shutdownNow(); }
        });
        scheduler.scheduleWithFixedDelay(() -> {
            if (!queued.compareAndSet(false, true)) return;
            SwingUtilities.invokeLater(() -> {
                try {
                    if (frame.isDisplayable()) operations.notifyDue();
                    failed.set(false);
                } catch (RuntimeException ex) {
                    if (failed.compareAndSet(false, true)) LOG.log(Level.WARNING, "시간 알림 처리 실패", ex);
                } finally {
                    queued.set(false);
                }
            });
        }, 0, 1, TimeUnit.SECONDS);
    }
}
