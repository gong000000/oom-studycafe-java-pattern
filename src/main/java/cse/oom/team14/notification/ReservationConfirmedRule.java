package cse.oom.team14.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 새 예약과 좌석 준비 완료 알림을 만든다. */
public final class ReservationConfirmedRule implements NotificationRule {
    private final NotificationService notifications;

    public ReservationConfirmedRule(NotificationService notifications) {
        if (notifications == null) throw new IllegalArgumentException("알림 서비스가 필요합니다.");
        this.notifications = notifications;
    }

    @Override
    public List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now) {
        List<Notification> candidates = new ArrayList<>();
        for (var reservation : after.reservations()) {
            if (before.reservationIds().contains(reservation.id())) continue;
            candidates.add(notifications.reservationConfirmed(reservation, now));
            String preparation = before.readySeats().get(reservation.seatKey());
            if (preparation != null) {
                candidates.add(notifications.seatReady(reservation, preparation, now));
            }
        }
        return candidates;
    }
}
