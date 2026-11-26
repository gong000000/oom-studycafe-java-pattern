package cse.oom.team14.notification;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.state.SeatNotice;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** 알림 규칙 평가에 필요한 예약·좌석·재고 스냅샷이다. */
public record NotificationContext(List<Reservation> reservations, Map<String, String> readySeats,
                                  Map<Drink, Integer> stock, Map<String, SeatNotice> states,
                                  Predicate<String> notificationExists) {
    public NotificationContext {
        reservations = List.copyOf(Objects.requireNonNull(reservations, "reservations"));
        readySeats = Map.copyOf(Objects.requireNonNull(readySeats, "readySeats"));
        stock = Map.copyOf(Objects.requireNonNull(stock, "stock"));
        states = Map.copyOf(Objects.requireNonNull(states, "states"));
        Objects.requireNonNull(notificationExists, "notificationExists");
    }

    public Set<String> reservationIds() {
        return reservations.stream().map(Reservation::id).collect(Collectors.toUnmodifiableSet());
    }

    public static NotificationContext empty(Predicate<String> notificationExists) {
        return new NotificationContext(List.of(), Map.of(), Map.of(), Map.of(), notificationExists);
    }
}
