package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CafeSession {
    private final DataStore store;
    private final List<Seat> seats = new ArrayList<>();
    private final ReservationBook reservations = new ReservationBook();
    private MemberRegistry members;
    private OrderBook orders;
    private long revision;
    private List<Notification> notifications = List.of();
    private Map<Drink, Integer> stock = Map.of();

    private CafeSession(DataStore store) {
        this.store = store;
    }

    public static CafeSession open(DataStore store, SeatFactory seatFactory) {
        return open(store, seatFactory, Map.of());
    }

    public static CafeSession open(DataStore store, SeatFactory seatFactory, Map<Drink, Integer> initialStock) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (seatFactory == null) throw new IllegalArgumentException("seatFactory must not be null");
        CafeSession session = new CafeSession(store);
        session.restore(seatFactory, Map.copyOf(initialStock));
        return session;
    }

    private void restore(SeatFactory seatFactory, Map<Drink, Integer> initialStock) {
        try {
            var saved = store.loadOperationalSnapshot();
            if (saved.isPresent()) {
                OperationalSnapshot snapshot = saved.get();
                revision = snapshot.revision();
                seats.addAll(snapshot.seats());
                members = new MemberRegistry(snapshot.members());
                orders = new OrderBook(snapshot.orders());
                reservations.putAll(snapshot.reservations());
                notifications = List.copyOf(snapshot.notifications());
                Map<Drink, Integer> restoredStock = new EnumMap<>(Drink.class);
                restoredStock.putAll(initialStock);
                restoredStock.putAll(snapshot.stock());
                stock = Map.copyOf(restoredStock);
                return;
            }
            List<Seat> loadedSeats = store.loadSeats();
            seats.addAll(loadedSeats.isEmpty() ? seatFactory.createDefaultLayout() : loadedSeats);
            members = new MemberRegistry(store.loadMembers());
            orders = new OrderBook(store.loadOrders());
            reservations.putAll(store.loadReservations());
            stock = initialStock;
        } catch (IOException e) {
            throw new UncheckedIOException("저장 데이터를 복원하지 못했습니다.", e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("저장 데이터 형식을 읽을 수 없습니다.", e);
        }
    }

    public void save() throws IOException {
        commit(stock, List.of());
    }

    public List<Notification> commit(Map<Drink, Integer> nextStock, List<Notification> candidates)
            throws IOException {
        Map<String, Notification> inbox = new LinkedHashMap<>();
        notifications.forEach(notification -> inbox.put(notification.id(), notification));
        List<Notification> added = new ArrayList<>();
        for (Notification candidate : candidates) {
            if (inbox.putIfAbsent(candidate.id(), candidate) == null) added.add(candidate);
        }
        List<Notification> nextInbox = List.copyOf(inbox.values());
        Map<Drink, Integer> savedStock = Map.copyOf(nextStock);
        OperationalSnapshot snapshot = new OperationalSnapshot(revision + 1, seats, members.getMembers(),
                orders.getOrders(), reservations.all(), nextInbox, savedStock);
        store.saveOperationalSnapshot(snapshot, revision);
        revision = snapshot.revision();
        notifications = nextInbox;
        stock = savedStock;
        return List.copyOf(added);
    }

    public List<String> commandLog() throws IOException {
        return store.readCommandLog();
    }

    public String location() { return store.location(); }
    public List<Seat> seats() { return seats; }
    public MemberRegistry members() { return members; }
    public OrderBook orders() { return orders; }
    public ReservationBook reservations() { return reservations; }
    public Map<Drink, Integer> stock() { return stock; }

    public boolean hasNotification(String id) {
        return notifications.stream().anyMatch(notification -> notification.id().equals(id));
    }

    public List<Notification> notificationsForMember(String memberId) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        return notifications.stream().filter(notification -> memberId.equals(notification.memberId())).toList();
    }

    public List<Notification> adminNotifications() {
        return notifications.stream().filter(notification -> notification.memberId() == null).toList();
    }
}
