package cse.oom.team14;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationLocks;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.common.CafeConfig;
import cse.oom.team14.notification.DueNotificationRule;
import cse.oom.team14.notification.LowStockRule;
import cse.oom.team14.notification.NotificationContexts;
import cse.oom.team14.notification.NotificationRule;
import cse.oom.team14.notification.ReservationConfirmedRule;
import cse.oom.team14.notification.NotificationCoordinator;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.common.DataStoreRegistry;
import cse.oom.team14.common.CommandFileLogger;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.notification.StockLedger;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.NotificationService;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.StockService;
import cse.oom.team14.pass.PeriodPassService;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.CashPaymentProcessor;
import cse.oom.team14.payment.PaymentProcessor;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointPaymentProcessor;
import cse.oom.team14.payment.PointChargeService;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.PassRedemptionStrategy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingStrategies;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.PricingStrategy;
import cse.oom.team14.sales.SalesService;
import cse.oom.team14.seat.model.SeatLayout;
import cse.oom.team14.ui.CafeUiServices;
import cse.oom.team14.ui.StudyCafeFrame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.Clock;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** 애플리케이션 진입점. 설정·저장소·도메인 서비스·Swing UI를 조립한다. */
public class StudyCafeApp {
    private static final Logger LOG = Logger.getLogger(StudyCafeApp.class.getName());

    public static void main(String[] args) {
        try {
            start(DataStoreRegistry.instance()::open);
        } catch (IOException | RuntimeException ex) {
            LOG.log(Level.SEVERE, "스터디카페 시작 실패", ex);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, ex.getMessage(),
                    "스터디카페 시작 실패", JOptionPane.ERROR_MESSAGE));
        }
    }

    private static void start(Function<Path, DataStore> storeOpener) throws IOException {
        CafeConfig config = CafeConfig.load(System::getProperty);
        DataStore store = storeOpener.apply(config.dataDir());
        SeatLayout layout = config.seatLayout();
        int lowStockThreshold = config.lowStockThreshold();
        CafeSession cafe = CafeSession.open(store, layout, config.initialStock());
        provisionAdministrator(cafe);

        ZoneId zone = config.zone();
        Clock clock = Clock.system(zone);
        PriceList prices = config.priceList();
        PricingStrategy hourly = PricingStrategies.withStackedDiscounts(new HourlyStrategy(prices), config.discounts());
        PricingStrategy periodPass = new PeriodPassStrategy(prices);
        PricingService pricing = new PricingService(List.of(hourly, periodPass, new PassRedemptionStrategy()));
        NotificationSubject subject = new NotificationSubject();
        NotificationService notificationService = new NotificationService(zone);
        StockLedger stockLedger = new StockLedger(lowStockThreshold);
        NotificationRule dueRule = new DueNotificationRule(notificationService);
        List<NotificationRule> notificationRules = List.of(
                new ReservationConfirmedRule(notificationService),
                new LowStockRule(stockLedger),
                dueRule);
        NotificationCoordinator notifications = new NotificationCoordinator(cafe.notificationStore(),
                () -> NotificationContexts.capture(cafe.reservations().all(), cafe.seats(),
                        cafe.stock(), cafe::hasNotification),
                subject, clock, notificationRules, dueRule);
        CommandManager commands = CommandManager.withCommit(notifications::beginCommand);
        commands.addListener(new CommandFileLogger(store));
        ReservationPolicy reservationPolicy = new ReservationPolicy(cafe.reservations(), clock);
        BookingService booking = new BookingService(pricing, commands, cafe.reservations(), clock,
                reservationPolicy, cafe.periodPassBook(), new ReservationLocks(), cafe.reservationHistory());
        OrderService orders = new OrderService(cafe.orders(), commands, cafe.inventory(), lowStockThreshold);
        StockService stock = new StockService(cafe.inventory(), commands);
        MemberService memberService = new MemberService(cafe.members());
        List<PaymentProcessor> paymentProcessors = List.of(
                new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor());
        BillCalculator bills = new BillCalculator(cafe.reservations(), cafe.reservationHistory(),
                cafe.orders(), cafe.paymentBook(), zone);
        PaymentService payments = new PaymentService(bills, cafe.paymentBook(), cafe.members(),
                commands, clock, paymentProcessors);
        PeriodPassService periodPasses = new PeriodPassService(cafe.periodPassBook(), payments, prices, commands, clock);
        PointChargeService pointCharges = new PointChargeService(payments, commands);
        SalesService sales = new SalesService(cafe.paymentBook(), cafe.orders(), cafe.reservations(),
                cafe.reservationHistory(), cafe.building(), zone);

        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame(
                    new CafeUiServices(cafe, booking, commands, orders, stock, memberService, prices, subject,
                            payments, sales, periodPasses, pointCharges),
                    config.cafeName(), config.setupName(), zone);
            frame.setSize(1080, 620);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            scheduleNotifications(frame, notifications);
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

    private static void scheduleNotifications(StudyCafeFrame frame, NotificationCoordinator notifications) {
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
                    if (frame.isDisplayable()) notifications.notifyDue();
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
