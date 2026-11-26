package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.pass.PassUsage;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.Refund;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Seat;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 한 리비전의 전체 운영 상태를 담는 불변 스냅샷이다. */
public record OperationalSnapshot(long revision, List<Seat> seats, List<Member> members,
        List<Order> orders, List<Reservation> reservations, List<Notification> notifications,
        Map<Drink, Integer> stock, Set<String> clearedNotificationIds,
        List<Payment> payments, List<Refund> refunds,
        List<PeriodPass> periodPasses, List<PassUsage> passUsages,
        List<ReservationHistoryEntry> reservationHistory) {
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
        payments = List.copyOf(payments == null ? List.of() : payments);
        refunds = List.copyOf(refunds == null ? List.of() : refunds);
        periodPasses = List.copyOf(periodPasses == null ? List.of() : periodPasses);
        passUsages = List.copyOf(passUsages == null ? List.of() : passUsages);
        reservationHistory = List.copyOf(reservationHistory == null ? List.of() : reservationHistory);
        if (stock.values().stream().anyMatch(quantity -> quantity < 0)) {
            throw new IllegalArgumentException("재고 수량은 음수일 수 없습니다.");
        }
    }

    public OperationalSnapshot(long revision, List<Seat> seats, List<Member> members,
                               List<Order> orders, List<Reservation> reservations,
                               List<Notification> notifications, Map<Drink, Integer> stock,
                               Set<String> clearedNotificationIds) {
        this(revision, seats, members, orders, reservations, notifications, stock,
                clearedNotificationIds, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public OperationalSnapshot(long revision, List<Seat> seats, List<Member> members,
                               List<Order> orders, List<Reservation> reservations,
                               List<Notification> notifications, Map<Drink, Integer> stock,
                               Set<String> clearedNotificationIds, List<Payment> payments,
                               List<Refund> refunds) {
        this(revision, seats, members, orders, reservations, notifications, stock,
                clearedNotificationIds, payments, refunds, List.of(), List.of(), List.of());
    }

    public OperationalSnapshot(long revision, List<Seat> seats, List<Member> members,
                               List<Order> orders, List<Reservation> reservations,
                               List<Notification> notifications, Map<Drink, Integer> stock,
                               Set<String> clearedNotificationIds, List<Payment> payments,
                               List<Refund> refunds, List<PeriodPass> periodPasses,
                               List<PassUsage> passUsages) {
        this(revision, seats, members, orders, reservations, notifications, stock,
                clearedNotificationIds, payments, refunds, periodPasses, passUsages, List.of());
    }
}
