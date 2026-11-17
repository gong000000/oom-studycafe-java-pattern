package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record OperationalSnapshot(long revision, List<Seat> seats, List<Member> members,
        List<Order> orders, List<Reservation> reservations, List<Notification> notifications,
        Map<Drink, Integer> stock, Set<String> clearedNotificationIds) {
    public OperationalSnapshot {
        if (revision < 1) {
            throw new IllegalArgumentException("저장본 번호는 1 이상이어야 합니다.");
        }
        seats = List.copyOf(seats);
        members = List.copyOf(members);
        orders = List.copyOf(orders);
        reservations = List.copyOf(reservations);
        notifications = List.copyOf(notifications);
        stock = Map.copyOf(stock);
        clearedNotificationIds = Set.copyOf(clearedNotificationIds);
        if (stock.values().stream().anyMatch(quantity -> quantity < 0)) {
            throw new IllegalArgumentException("재고 수량은 음수일 수 없습니다.");
        }
    }
}
