package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class CafeSession {
    private final DataStore store;
    private final List<Seat> seats = new ArrayList<>();
    private final ReservationBook reservations = new ReservationBook();
    private MemberRegistry members;
    private OrderBook orders;

    private CafeSession(DataStore store) {
        this.store = store;
    }

    public static CafeSession open(DataStore store, SeatFactory seatFactory) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (seatFactory == null) throw new IllegalArgumentException("seatFactory must not be null");
        CafeSession session = new CafeSession(store);
        session.restore(seatFactory);
        return session;
    }

    private void restore(SeatFactory seatFactory) {
        List<Seat> loadedSeats = read("좌석", store::loadSeats);
        if (loadedSeats.isEmpty()) {
            seats.addAll(seatFactory.createDefaultLayout());
        } else {
            seats.addAll(loadedSeats);
        }
        members = new MemberRegistry(read("회원", store::loadMembers));
        orders = new OrderBook(read("주문", store::loadOrders));
        reservations.putAll(read("예약", store::loadReservations));
    }

    public void save() throws IOException {
        store.saveSeats(seats);
        store.saveMembers(members.getMembers());
        store.saveOrders(orders.getOrders());
        store.saveReservations(reservations.all());
    }

    public void saveQuietly() {
        try {
            save();
        } catch (IOException ex) {
            System.out.println("저장에 실패했습니다: " + ex.getMessage());
        }
    }

    public List<String> commandLog() throws IOException {
        return store.readCommandLog();
    }

    public DataStore store() { return store; }
    public List<Seat> seats() { return seats; }
    public MemberRegistry members() { return members; }
    public OrderBook orders() { return orders; }
    public ReservationBook reservations() { return reservations; }

    private interface Loader<T> {
        List<T> load() throws IOException, ClassNotFoundException;
    }

    private <T> List<T> read(String what, Loader<T> loader) {
        try {
            return loader.load();
        } catch (Exception e) {
            System.out.println(what + " 파일을 읽지 못해 기본값으로 시작합니다: " + e.getMessage());
            return List.of();
        }
    }
}
