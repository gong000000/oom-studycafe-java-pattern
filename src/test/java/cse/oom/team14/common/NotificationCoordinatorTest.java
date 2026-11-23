package cse.oom.team14.common;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationLocks;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.order.StockService;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.DueNotificationRule;
import cse.oom.team14.notification.LowStockRule;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationRule;
import cse.oom.team14.notification.ReservationConfirmedRule;
import cse.oom.team14.notification.NotificationContexts;
import cse.oom.team14.notification.NotificationCoordinator;
import cse.oom.team14.notification.NotificationService;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.notification.StockLedger;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class NotificationCoordinatorTest {
    private static final Instant START = Instant.parse("2026-12-01T09:00:00Z");
    private static final TimeRange PERIOD = new TimeRange(START, START.plusSeconds(7200));
    private static final TicketSelection TICKET = new TicketSelection.SingleUse(2);

    @TempDir Path data;
    private final MutableClock clock = new MutableClock();
    private final NotificationSubject subject = new NotificationSubject();

    private CafeSession open(FileDataStore store) {
        return CafeSession.open(store, SeatLayout.standard(), Map.of(Drink.LATTE, 4));
    }

    private BookingService booking(CafeSession cafe, CommandManager commands) {
        return new BookingService(request -> PricingQuote.of("HOURLY", "시간제", 3000, request),
                commands, cafe.reservations(), clock, new ReservationPolicy(cafe.reservations(), clock),
                new PeriodPassBook(), new ReservationLocks(), new ReservationHistoryBook());
    }

    private NotificationCoordinator newOperations(CafeSession cafe, int threshold) {
        NotificationService notificationService = new NotificationService(ZoneId.of("Asia/Seoul"));
        StockLedger stockLedger = new StockLedger(threshold);
        NotificationRule dueRule = new DueNotificationRule(notificationService);
        return new NotificationCoordinator(cafe.notificationStore(),
                () -> NotificationContexts.capture(cafe.reservations().all(), cafe.seats(),
                        cafe.stock(), cafe::hasNotification),
                subject, clock,
                List.of(new ReservationConfirmedRule(notificationService), new LowStockRule(stockLedger), dueRule),
                dueRule);
    }

    @Test
    void rejectsFailedReservationAndUndoSavesWithoutChangingHistoryOrNotifying() {
        FailingStore store = new FailingStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        BookingService booking = booking(cafe, commands);
        Seat seat = cafe.seats().getFirst();
        List<Notification> delivered = new ArrayList<>();
        subject.subscribeMember("a", delivered::add);

        store.rejectWrites = true;
        assertThrows(CommitHook.SaveFailure.class, () -> booking.reserve("a", seat, PERIOD, TICKET));
        assertTrue(seat.isEmpty());
        assertTrue(cafe.reservations().all().isEmpty());
        assertFalse(commands.canUndo());
        assertTrue(delivered.isEmpty());
        assertTrue(open(store).notificationsForMember("a").isEmpty());

        store.rejectWrites = false;
        Reservation saved = booking.reserve("a", seat, PERIOD, TICKET);
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED), types(delivered));
        assertEquals(saved, open(store).reservations().find(seat.getSeatKey()).orElseThrow());

        store.rejectWrites = true;
        assertThrows(CommitHook.SaveFailure.class, commands::undo);
        assertTrue(commands.canUndo());
        assertFalse(commands.canRedo());
        assertEquals(saved, cafe.reservations().find(seat.getSeatKey()).orElseThrow());

        store.rejectWrites = false;
        commands.undo();
        commands.redo();
        assertEquals(1, delivered.size());
        assertEquals(1, open(store).notificationsForMember("a").size());
    }

    @Test
    void timerUsesSavedReservationAndReschedulesAfterExtensionAndRestart() {
        FileDataStore store = new FileDataStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        BookingService booking = booking(cafe, commands);
        Seat seat = cafe.seats().getFirst();
        booking.reserve("a", seat, PERIOD, TICKET);

        clock.now = START.minusNanos(1);
        operations.notifyDue();
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED), types(cafe.notificationsForMember("a")));
        clock.now = START;
        operations.notifyDue();
        operations.notifyDue();
        booking.checkIn("a", seat);
        booking.goOut("a", seat);

        clock.now = PERIOD.end().minusSeconds(601);
        operations.notifyDue();
        assertEquals(2, cafe.notificationsForMember("a").size());
        clock.now = PERIOD.end().minusSeconds(600);
        operations.notifyDue();
        assertEquals(NotificationType.CHECK_OUT_REMINDER, cafe.notificationsForMember("a").getLast().type());
        booking.back("a", seat);
        booking.extend("a", seat, 30);

        CafeSession reopened = open(store);
        NotificationCoordinator restarted = newOperations(reopened, 2);
        restarted.notifyDue();
        assertEquals(3, reopened.notificationsForMember("a").size());
        clock.now = PERIOD.end().plusSeconds(1500);
        restarted.notifyDue();
        restarted.notifyDue();
        assertEquals(4, reopened.notificationsForMember("a").size());
        assertTrue(reopened.notificationsForMember("a").getLast().message().contains("5분"));
    }

    @Test
    void checkInBeforePollingSavesBothDueAlertsExactlyOnce() {
        FailingStore store = new FailingStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        BookingService booking = booking(cafe, commands);
        Seat seat = cafe.seats().getFirst();
        List<Notification> delivered = new ArrayList<>();
        subject.subscribeMember("a", delivered::add);
        booking.reserve("a", seat, PERIOD, TICKET);

        clock.now = PERIOD.end().minusSeconds(300);
        store.rejectWrites = true;
        assertThrows(CommitHook.SaveFailure.class, () -> booking.checkIn("a", seat));
        assertEquals(SeatStatus.RESERVED, seat.getStatus());
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED), types(delivered));
        store.rejectWrites = false;

        booking.checkIn("a", seat);
        commands.undo();
        commands.redo();
        operations.notifyDue();
        CafeSession reopened = open(store);
        newOperations(reopened, 2).notifyDue();

        List<NotificationType> expected = List.of(NotificationType.RESERVATION_CONFIRMED,
                NotificationType.CHECK_IN_AVAILABLE, NotificationType.CHECK_OUT_REMINDER);
        assertEquals(expected, types(delivered));
        assertEquals(expected, types(reopened.notificationsForMember("a")));
    }

    @Test
    void timerDoesNotRedeliverClearedAlertsAfterPollingOrRestart() throws IOException {
        FileDataStore store = new FileDataStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        BookingService booking = booking(cafe, CommandManager.withCommit(operations::beginCommand));
        Seat seat = cafe.seats().getFirst();
        Member member = new Member("a", "회원 A", "010");
        List<Notification> delivered = new ArrayList<>();
        subject.subscribeMember("a", delivered::add);
        booking.reserve("a", seat, PERIOD, TICKET);

        clock.now = START;
        operations.notifyDue();
        cafe.clearNotifications(member);
        operations.notifyDue();
        assertTrue(cafe.notificationsForMember("a").isEmpty());

        booking.checkIn("a", seat);
        clock.now = PERIOD.end().minusSeconds(600);
        operations.notifyDue();
        cafe.clearNotifications(member);
        CafeSession reopened = open(store);
        newOperations(reopened, 2).notifyDue();

        assertTrue(reopened.notificationsForMember("a").isEmpty());
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED, NotificationType.CHECK_IN_AVAILABLE,
                NotificationType.CHECK_OUT_REMINDER), types(delivered));
    }

    @Test
    void cleaningIsAnnouncedOnlyOnTheNextSavedReservationEvenAfterUndo() {
        CafeSession cafe = open(new FileDataStore(data));
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        BookingService booking = booking(cafe, commands);
        Seat seat = cafe.seats().getFirst();
        booking.reserve("a", seat, PERIOD, TICKET);
        clock.now = START;
        booking.checkIn("a", seat);
        booking.checkOut("a", seat);
        booking.clean(seat);
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED, NotificationType.CHECK_IN_AVAILABLE),
                types(cafe.notificationsForMember("a")));
        assertTrue(cafe.notificationsForMember("b").isEmpty());

        TimeRange next = new TimeRange(START.plusSeconds(1800), START.plusSeconds(9000));
        booking.reserve("b", seat, next, TICKET);
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED, NotificationType.SEAT_READY),
                types(cafe.notificationsForMember("b")));
        commands.undo();
        booking.reserve("c", seat, next, TICKET);
        assertEquals(List.of(NotificationType.RESERVATION_CONFIRMED), types(cafe.notificationsForMember("c")));
    }

    @Test
    void rejectsInsufficientStockAndOnlyNotifiesAdminAtOrBelowThreshold() {
        FileDataStore store = new FileDataStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        OrderService orders = new OrderService(cafe.orders(), commands, cafe.inventory(), 2);
        Member member = new Member("a", "회원 A", "010");
        List<Notification> admin = new ArrayList<>();
        List<Notification> user = new ArrayList<>();
        subject.subscribeAdmin(admin::add);
        subject.subscribeMember("a", user::add);

        orders.place(member, Drink.LATTE, 1);
        assertTrue(admin.isEmpty());
        orders.place(member, Drink.LATTE, 1);
        assertEquals(List.of(NotificationType.LOW_STOCK), types(admin));
        assertEquals(2, open(store).stock().get(Drink.LATTE));
        assertTrue(user.isEmpty());

        assertThrows(IllegalStateException.class, () -> orders.place(member, Drink.LATTE, 3));
        assertEquals(2, orders.orders().size());
        assertEquals(1, admin.size());
        orders.cancel(orders.orders().getLast());
        assertEquals(3, cafe.stock().get(Drink.LATTE));
        commands.undo();
        assertEquals(2, cafe.stock().get(Drink.LATTE));
        assertEquals(1, admin.size());
        assertEquals(types(admin), types(open(store).adminNotifications()));
    }

    @Test
    void stockAdjustmentIsSavedAndUndoableThroughTheCommandBus() throws Exception {
        FileDataStore store = new FileDataStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);

        new StockService(cafe.inventory(), commands).adjust(Drink.LATTE, 1);
        assertEquals(1, open(store).stock().get(Drink.LATTE));

        commands.undo();
        assertEquals(4, open(store).stock().get(Drink.LATTE));
    }

    @Test
    void newOrdersAfterRestockSendSeparateAlertsAtTheSameQuantity() {
        FileDataStore store = new FileDataStore(data);
        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        OrderService orders = new OrderService(cafe.orders(), commands, cafe.inventory(), 2);
        StockService stock = new StockService(cafe.inventory(), commands);
        Member member = new Member("a", "회원 A", "010");
        List<Notification> admin = new ArrayList<>();
        subject.subscribeAdmin(admin::add);

        orders.place(member, Drink.LATTE, 2);
        stock.adjust(Drink.LATTE, 3);
        orders.place(member, Drink.LATTE, 1);

        assertEquals(2, cafe.stock().get(Drink.LATTE));
        assertEquals(List.of(NotificationType.LOW_STOCK, NotificationType.LOW_STOCK), types(admin));
        assertNotEquals(admin.getFirst().id(), admin.getLast().id());
        assertEquals(admin, open(store).adminNotifications());
    }

    @Test
    void cancelingAMigratedOrderDoesNotRestockAnItemThatWasNeverDeducted() throws Exception {
        FileDataStore store = new FileDataStore(data);
        Order legacy = new Order(1, "a", "회원 A", Drink.LATTE);
        var field = Order.class.getDeclaredField("stockEventKey");
        field.setAccessible(true);
        field.set(legacy, null);
        LegacyDataFiles.write(data, "orders.dat", List.of(legacy));

        CafeSession cafe = open(store);
        NotificationCoordinator operations = newOperations(cafe, 2);
        CommandManager commands = CommandManager.withCommit(operations::beginCommand);
        OrderService orders = new OrderService(cafe.orders(), commands, cafe.inventory(), 2);
        orders.cancel(orders.orders().getFirst());

        assertEquals(4, open(store).stock().get(Drink.LATTE));
    }

    private static List<NotificationType> types(List<Notification> notifications) {
        return notifications.stream().map(Notification::type).toList();
    }

    private static final class MutableClock extends Clock {
        Instant now = START.minusSeconds(1800);

        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
    }

    private static final class FailingStore extends FileDataStore {
        boolean rejectWrites;

        FailingStore(Path dir) {
            super(dir);
        }

        @Override
        public void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) throws IOException {
            if (rejectWrites) throw new IOException("test write failure");
            super.saveOperationalSnapshot(snapshot, expectedRevision);
        }
    }
}
