package cse.oom.team14.notification;

import cse.oom.team14.common.CafeSession;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.core.persistence.CommitPhase;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatNotice;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NotificationCoordinator {
    private final CafeSession cafe;
    private final NotificationPublisher publisher;
    private final Clock clock;
    private final List<NotificationRule> executeRules;
    private final NotificationRule dueRule;

    public NotificationCoordinator(CafeSession cafe, NotificationPublisher publisher, Clock clock,
                                   NotificationService notifications, StockLedger stockLedger) {
        if (cafe == null) throw new IllegalArgumentException("세션이 필요합니다.");
        if (publisher == null) throw new IllegalArgumentException("알림 발행자가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (notifications == null) throw new IllegalArgumentException("알림 서비스가 필요합니다.");
        if (stockLedger == null) throw new IllegalArgumentException("재고 장부가 필요합니다.");
        NotificationRule due = new DueNotificationRule(notifications);
        this.cafe = cafe;
        this.publisher = publisher;
        this.clock = clock;
        this.executeRules = List.of(new ReservationConfirmedRule(notifications),
                new LowStockRule(stockLedger), due);
        this.dueRule = due;
    }

    public NotificationCoordinator(CafeSession cafe, NotificationPublisher publisher, Clock clock,
                                   List<NotificationRule> executeRules, NotificationRule dueRule) {
        if (cafe == null) throw new IllegalArgumentException("세션이 필요합니다.");
        if (publisher == null) throw new IllegalArgumentException("알림 발행자가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (executeRules == null || executeRules.isEmpty() || executeRules.stream().anyMatch(rule -> rule == null)) {
            throw new IllegalArgumentException("실행 규칙이 하나 이상 필요합니다.");
        }
        if (dueRule == null) throw new IllegalArgumentException("마감 규칙이 필요합니다.");
        this.cafe = cafe;
        this.publisher = publisher;
        this.clock = clock;
        this.executeRules = List.copyOf(executeRules);
        this.dueRule = dueRule;
    }

    public CommitHook.Pending beginCommand() {
        NotificationContext before = context();
        return action -> {
            NotificationContext after = context();
            List<NotificationRule> rules = action == CommitPhase.EXECUTE
                    ? executeRules : List.of(dueRule);
            List<Notification> candidates = new ArrayList<>();
            Instant now = clock.instant();
            for (NotificationRule rule : rules) {
                candidates.addAll(rule.evaluate(before, after, now));
            }
            List<Notification> saved = commit(candidates);
            return () -> saved.forEach(publisher::publish);
        };
    }

    public void notifyDue() {
        NotificationContext current = context();
        List<Notification> due = dueRule.evaluate(
                NotificationContext.empty(cafe::hasNotification), current, clock.instant());
        if (!due.isEmpty()) commit(due).forEach(publisher::publish);
    }

    private NotificationContext context() {
        List<Reservation> reservations = cafe.reservations().all();
        Map<String, String> readySeats = new HashMap<>();
        Map<String, SeatNotice> states = new HashMap<>();
        for (Seat seat : cafe.seats()) {
            if (seat.readyAfterCleanKey() != null) {
                readySeats.put(seat.getSeatKey(), seat.readyAfterCleanKey());
            }
            seat.dueNotice().ifPresent(notice -> states.put(seat.getSeatKey(), notice));
        }
        return new NotificationContext(reservations, readySeats, cafe.stock(), states, cafe::hasNotification);
    }

    private List<Notification> commit(List<Notification> candidates) {
        try {
            return cafe.commit(candidates);
        } catch (IOException ex) {
            String message = ex instanceof DataStore.StaleRevisionException
                    ? ex.getMessage()
                    : "저장에 실패하여 변경 사항을 취소했습니다.";
            throw new CommitHook.SaveFailure(message, ex);
        }
    }
}
