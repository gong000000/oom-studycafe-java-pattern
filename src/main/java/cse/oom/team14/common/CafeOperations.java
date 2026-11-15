package cse.oom.team14.common;

import cse.oom.team14.common.command.CommandAction;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.notification.ReservationSubject;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Uses the committed cafe state to build the inbox and drive live observers. */
public final class CafeOperations {
    private static final Duration REMINDER_LEAD = Duration.ofMinutes(10);
    private static final DateTimeFormatter LOCAL_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Asia/Seoul"));

    private record OrderStock(String key, Drink drink, int quantity) {
    }

    private final CafeSession cafe;
    private final ReservationSubject subject;
    private final Clock clock;
    private final int threshold;

    public CafeOperations(CafeSession cafe, ReservationSubject subject, Clock clock, int threshold) {
        this.cafe = cafe;
        this.subject = subject;
        this.clock = clock;
        this.threshold = threshold;
    }

    /** Creates the transaction's input from the state before the command changes it. */
    public CommandManager.PendingCommit beginCommand() {
        Set<String> reservations = cafe.reservations().all().stream().map(Reservation::id)
                .collect(Collectors.toSet());
        Map<String, String> readySeats = new HashMap<>();
        for (Seat seat : cafe.seats()) {
            if (seat.readyAfterCleanKey() != null) {
                readySeats.put(seat.getSeatKey(), seat.readyAfterCleanKey());
            }
        }
        Map<String, OrderStock> orders = activeOrders();

        return action -> {
            Instant now = clock.instant();
            List<Notification> candidates = new ArrayList<>();
            if (action == CommandAction.EXECUTE) {
                for (Reservation reservation : cafe.reservations().all()) {
                    if (reservations.contains(reservation.id())) continue;
                    candidates.add(forMember(reservation, NotificationType.RESERVATION_CONFIRMED, now,
                            "예약 완료 · " + reservation.seatKey() + " · "
                                    + LOCAL_TIME.format(reservation.period().start()) + " ~ "
                                    + LOCAL_TIME.format(reservation.period().end()), ""));
                    String preparation = readySeats.get(reservation.seatKey());
                    if (preparation != null) {
                        candidates.add(new Notification(NotificationType.SEAT_READY + ":" + preparation,
                                NotificationType.SEAT_READY, reservation.memberId(), now,
                                "좌석 준비 완료 · " + reservation.seatKey() + " · 입실 "
                                        + LOCAL_TIME.format(reservation.period().start()) + "부터"));
                    }
                }
            }
            Map<Drink, Integer> nextStock = updateStock(orders, action, candidates, now);
            candidates.addAll(dueNotifications(now));
            List<Notification> saved = commit(nextStock, candidates);
            return () -> saved.forEach(subject::publish);
        };
    }

    public void notifyDue() {
        List<Notification> due = dueNotifications(clock.instant());
        if (!due.isEmpty()) commit(cafe.stock(), due).forEach(subject::publish);
    }

    private Map<String, OrderStock> activeOrders() {
        Map<String, OrderStock> orders = new HashMap<>();
        for (Order order : cafe.orders().getOrders()) {
            String key = order.stockEventKey();
            if (key != null && order.getState().status() != OrderStatus.CANCELED) {
                orders.put(key, new OrderStock(key, order.getDrink(), order.getQuantity()));
            }
        }
        return orders;
    }

    private Map<Drink, Integer> updateStock(Map<String, OrderStock> before, CommandAction action,
                                            List<Notification> candidates, Instant now) {
        Map<String, OrderStock> after = activeOrders();
        Map<Drink, Integer> next = new EnumMap<>(Drink.class);
        next.putAll(cafe.stock());

        for (OrderStock removed : before.values()) {
            if (!after.containsKey(removed.key())) next.merge(removed.drink(), removed.quantity(), Math::addExact);
        }
        for (OrderStock added : after.values()) {
            if (before.containsKey(added.key())) continue;
            int remaining = next.getOrDefault(added.drink(), 0) - added.quantity();
            if (remaining < 0) throw new IllegalStateException(added.drink().getLabel() + " 재고가 부족합니다.");
            next.put(added.drink(), remaining);
            if (action == CommandAction.EXECUTE && remaining <= threshold) {
                candidates.add(new Notification(NotificationType.LOW_STOCK + ":" + added.key(),
                        NotificationType.LOW_STOCK, null, now,
                        "재고 부족 · " + added.drink().getLabel() + " " + remaining + "개 (기준 "
                                + threshold + "개)"));
            }
        }
        return next;
    }

    private List<Notification> dueNotifications(Instant now) {
        Map<String, SeatStatus> states = new HashMap<>();
        cafe.seats().forEach(seat -> states.put(seat.getSeatKey(), seat.getState().status()));
        List<Notification> due = new ArrayList<>();
        for (Reservation reservation : cafe.reservations().all()) {
            Instant start = reservation.period().start();
            Instant end = reservation.period().end();
            if (now.isBefore(start) || !now.isBefore(end)) continue;
            SeatStatus status = states.get(reservation.seatKey());
            Notification notice;
            if (status == SeatStatus.RESERVED) {
                notice = forMember(reservation, NotificationType.CHECK_IN_AVAILABLE, now,
                        "입실 가능 · " + reservation.seatKey(), "");
            } else if ((status == SeatStatus.OCCUPIED || status == SeatStatus.AWAY)
                    && !now.isBefore(end.minus(REMINDER_LEAD))) {
                Duration remaining = Duration.between(now, end);
                long seconds = remaining.toSeconds() + (remaining.getNano() == 0 ? 0 : 1);
                notice = forMember(reservation, NotificationType.CHECK_OUT_REMINDER, now,
                        "퇴실 예정 · " + reservation.seatKey() + " · 남은 시간 "
                                + (seconds / 60) + "분 " + (seconds % 60) + "초", ":" + end);
            } else {
                continue;
            }
            if (!cafe.hasNotification(notice.id())) due.add(notice);
        }
        return due;
    }

    private Notification forMember(Reservation reservation, NotificationType type, Instant now,
                                   String message, String suffix) {
        return new Notification(type + ":" + reservation.id() + suffix, type, reservation.memberId(), now, message);
    }

    private List<Notification> commit(Map<Drink, Integer> stock, List<Notification> candidates) {
        try {
            return cafe.commit(stock, candidates);
        } catch (IOException ex) {
            throw new CommandManager.SaveFailure(ex);
        }
    }
}
