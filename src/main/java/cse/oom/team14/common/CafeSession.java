package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationInbox;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CafeSession {
    private final DataStore store;
    private final List<Seat> seats = new ArrayList<>();
    private final ReservationBook reservations = new ReservationBook();
    private MemberRegistry members;
    private OrderBook orders;
    private long revision;
    private NotificationInbox inbox = new NotificationInbox();
    private Inventory inventory = new Inventory(Map.of());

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
        return session;
    }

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

    List<Notification> commit(List<Notification> candidates) throws IOException {
        NotificationInbox.AddResult result = inbox.addAll(candidates);
        saveSnapshot(result.inbox().notifications(), result.inbox().clearedIds());
        inbox = result.inbox();
        return result.added();
    }

    private void saveSnapshot(List<Notification> nextInbox, java.util.Set<String> nextClearedIds)
            throws IOException {
        Map<Drink, Integer> savedStock = inventory.snapshot();
        OperationalSnapshot snapshot = new OperationalSnapshot(revision + 1, seats, members.getMembers(),
                orders.getOrders(), reservations.all(), nextInbox, savedStock, nextClearedIds);
        store.saveOperationalSnapshot(snapshot, revision);
        revision = snapshot.revision();
        inbox = new NotificationInbox(snapshot.notifications(), snapshot.clearedNotificationIds());
        inventory.restore(savedStock);
    }

    public List<String> commandLog() throws IOException {
        return store.readCommandLog();
    }

    public List<Seat> seats() { return List.copyOf(seats); }
    public MemberRegistry members() { return members; }
    public OrderBook orders() { return orders; }
    public ReservationBook reservations() { return reservations; }
    public Map<Drink, Integer> stock() { return inventory.snapshot(); }
    public Inventory inventory() { return inventory; }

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
        NotificationInbox previous = inbox;
        NotificationInbox next = inbox.clearedFor(recipient);
        if (next.notifications().size() == previous.notifications().size()) return;
        inbox = next;
        try {
            commit(List.of());
        } catch (IOException | RuntimeException failure) {
            inbox = previous;
            throw failure;
        }
    }
}
