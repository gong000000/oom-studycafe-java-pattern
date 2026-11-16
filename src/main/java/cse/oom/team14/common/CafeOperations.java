package cse.oom.team14.common;

import cse.oom.team14.common.command.CommandAction;
import cse.oom.team14.common.command.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationPublisher;
import cse.oom.team14.order.model.Drink;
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
import java.util.Set;
import java.util.stream.Collectors;

public final class CafeOperations {
    private final CafeSession cafe;
    private final NotificationPublisher subject;
    private final Clock clock;
    private final StockLedger stockLedger;
    private final NotificationService notifications = new NotificationService();

    public CafeOperations(CafeSession cafe, NotificationPublisher subject, Clock clock, int threshold) {
        this.cafe = cafe;
        this.subject = subject;
        this.clock = clock;
        this.stockLedger = new StockLedger(threshold);
    }

    public CommitHook.Pending beginCommand() {
        Set<String> reservations = cafe.reservations().all().stream().map(Reservation::id)
                .collect(Collectors.toSet());
        Map<String, String> readySeats = new HashMap<>();
        for (Seat seat : cafe.seats()) {
            if (seat.readyAfterCleanKey() != null) {
                readySeats.put(seat.getSeatKey(), seat.readyAfterCleanKey());
            }
        }
        Map<Drink, Integer> stockBefore = cafe.stock();
        Map<String, SeatNotice> statesBefore = states();

        return action -> {
            Instant now = clock.instant();
            List<Notification> candidates = action == CommandAction.EXECUTE
                    ? notifications.confirmed(reservations, cafe.reservations().all(), readySeats, now)
                    : new ArrayList<>();
            if (action == CommandAction.EXECUTE) {
                stockLedger.lowStock(stockBefore, cafe.stock(), now, candidates::add);
            }
            candidates.addAll(notifications.due(cafe.reservations().all(), states(), statesBefore,
                    now, cafe::hasNotification));
            List<Notification> saved = commit(candidates);
            return () -> saved.forEach(subject::publish);
        };
    }

    public void notifyDue() {
        List<Notification> due = notifications.due(cafe.reservations().all(), states(), Map.of(),
                clock.instant(), cafe::hasNotification);
        if (!due.isEmpty()) commit(due).forEach(subject::publish);
    }

    public void clearNotifications(Member member) throws IOException {
        cafe.clearNotifications(member);
    }

    public void save() throws IOException {
        cafe.save();
    }

    private Map<String, SeatNotice> states() {
        Map<String, SeatNotice> states = new HashMap<>();
        cafe.seats().forEach(seat -> states.put(seat.getSeatKey(), seat.dueNotice().orElse(null)));
        return states;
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
