package cse.oom.team14.notification;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatNotice;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** 현재 도메인 상태에서 알림 컨텍스트를 캡처한다. */
public final class NotificationContexts {
    private NotificationContexts() { }

    public static NotificationContext capture(List<Reservation> reservations, List<Seat> seats,
                                              Map<Drink, Integer> stock,
                                              Predicate<String> notificationExists) {
        if (reservations == null) throw new IllegalArgumentException("예약 목록이 필요합니다.");
        if (seats == null) throw new IllegalArgumentException("좌석 목록이 필요합니다.");
        if (stock == null) throw new IllegalArgumentException("재고가 필요합니다.");
        if (notificationExists == null) throw new IllegalArgumentException("알림 확인자가 필요합니다.");
        Map<String, String> readySeats = new HashMap<>();
        Map<String, SeatNotice> states = new HashMap<>();
        for (Seat seat : seats) {
            if (seat.readyAfterCleanKey() != null) {
                readySeats.put(seat.getSeatKey(), seat.readyAfterCleanKey());
            }
            seat.dueNotice().ifPresent(notice -> states.put(seat.getSeatKey(), notice));
        }
        return new NotificationContext(reservations, readySeats, stock, states, notificationExists);
    }
}
