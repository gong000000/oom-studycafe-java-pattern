package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationInbox;
import cse.oom.team14.notification.NotificationStore;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 좌석·회원·예약·주문·결제·알림 상태를 보관하고 운영 스냅샷을 저장·복원한다. */
public final class CafeSession {
    private final DataStore store;
    private final List<Seat> seats = new ArrayList<>();
    private Building building;
    private final ReservationBook reservations = new ReservationBook();
    private MemberRegistry members;
    private OrderBook orders;
    private long revision;
    private NotificationInbox inbox = new NotificationInbox();
    private Inventory inventory = new Inventory(Map.of());
    private PaymentBook payments = new PaymentBook();
    private PeriodPassBook periodPasses = new PeriodPassBook();
    private ReservationHistoryBook reservationHistory = new ReservationHistoryBook();

    private CafeSession(DataStore store) {
        this.store = store;
    }

    public static CafeSession open(DataStore store, SeatLayout layout) {
        return open(store, layout, Map.of());
    }

    public static CafeSession open(DataStore store, SeatLayout layout, Map<Drink, Integer> initialStock) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (layout == null) throw new IllegalArgumentException("layout must not be null");
        CafeSession session = new CafeSession(store);
        session.restore(layout, Map.copyOf(initialStock));
        session.building = Building.from(session.seats);
        return session;
    }

/** 저장 스냅샷 또는 레거시 파일에서 운영 상태를 복원한다. */
    private void restore(SeatLayout layout, Map<Drink, Integer> initialStock) {
        try {
            var saved = store.loadOperationalSnapshot();
            if (saved.isPresent()) {
                OperationalSnapshot snapshot = saved.get();
                revision = snapshot.revision();
                seats.addAll(snapshot.seats());
                members = new MemberRegistry(snapshot.members());
                orders = new OrderBook(snapshot.orders());
                reservations.putAll(snapshot.reservations());
                inbox = new NotificationInbox(snapshot.notifications(), snapshot.clearedNotificationIds());
                Map<Drink, Integer> restoredStock = new EnumMap<>(Drink.class);
                restoredStock.putAll(initialStock);
                restoredStock.putAll(snapshot.stock());
                inventory = new Inventory(restoredStock);
                payments = new PaymentBook(snapshot.payments(), snapshot.refunds());
                periodPasses = new PeriodPassBook(snapshot.periodPasses(), snapshot.passUsages());
                reservationHistory = new ReservationHistoryBook(snapshot.reservationHistory());
                return;
            }
            List<Seat> loadedSeats = store.loadSeats();
            seats.addAll(loadedSeats.isEmpty() ? layout.build() : loadedSeats);
            members = new MemberRegistry(store.loadMembers());
            orders = new OrderBook(store.loadOrders());
            reservations.putAll(store.loadReservations());
            inventory = new Inventory(initialStock);
        } catch (IOException e) {
            throw new UncheckedIOException("저장 데이터를 복원하지 못했습니다.", e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("저장 데이터 형식을 읽을 수 없습니다.", e);
        }
    }

    public void save() throws IOException {
        commit(List.of());
    }

/** 알림 후보를 포함해 현재 세션을 다음 스냅샷으로 저장한다. */
    List<Notification> commit(List<Notification> candidates) throws IOException {
        return commit(inbox, candidates);
    }

    public NotificationStore notificationStore() {
        return new NotificationStore() {
            @Override
            public List<Notification> commit(List<Notification> candidates) throws IOException {
                return CafeSession.this.commit(candidates);
            }

            @Override
            public boolean hasNotification(String id) {
                return CafeSession.this.hasNotification(id);
            }
        };
    }

/** 알림 저장과 운영 스냅샷 저장을 함께 수행한다. */
    private List<Notification> commit(NotificationInbox currentInbox, List<Notification> candidates)
            throws IOException {
        NotificationInbox.AddResult result = currentInbox.addAll(candidates);
        NotificationInbox nextInbox = result.inbox();
        Map<Drink, Integer> savedStock = inventory.snapshot();
        OperationalSnapshot snapshot = new OperationalSnapshot(revision + 1, seats, members.getMembers(),
                orders.getOrders(), reservations.all(), nextInbox.notifications(), savedStock,
                nextInbox.clearedIds(), payments.payments(), payments.refunds(),
                periodPasses.passes(), periodPasses.usages(), reservationHistory.all());
        store.saveOperationalSnapshot(snapshot, revision);
        revision = snapshot.revision();
        inbox = nextInbox;
        inventory.restore(savedStock);
        return result.added();
    }

    public List<String> commandLog() throws IOException {
        return store.readCommandLog();
    }

    public List<Seat> seats() { return List.copyOf(seats); }
    public Building building() { return building; }
    public MemberRegistry members() { return members; }
    public OrderBook orders() { return orders; }
    public ReservationBook reservations() { return reservations; }
    public Map<Drink, Integer> stock() { return inventory.snapshot(); }
    public Inventory inventory() { return inventory; }
    public PaymentBook paymentBook() { return payments; }
    public PeriodPassBook periodPassBook() { return periodPasses; }
    public ReservationHistoryBook reservationHistory() { return reservationHistory; }

    public boolean hasNotification(String id) {
        return inbox.has(id);
    }

    public List<Notification> notificationsForMember(String memberId) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        return inbox.forMember(memberId);
    }

    public List<Notification> adminNotifications() {
        return inbox.forAdmin();
    }

    public void clearNotifications(Member member) throws IOException {
        if (member == null) throw new IllegalArgumentException("member must not be null");
        Recipient recipient = member.isAdmin() ? Recipient.admin() : Recipient.member(member.getMemberId());
        NotificationInbox clearedInbox = inbox.clearedFor(recipient);
        if (clearedInbox.notifications().size() != inbox.notifications().size()) {
            commit(clearedInbox, List.of());
        }
    }
}
