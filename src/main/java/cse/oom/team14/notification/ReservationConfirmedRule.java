package cse.oom.team14.notification;

import java.time.Instant;
import java.util.List;

public final class ReservationConfirmedRule implements NotificationRule {
    private final NotificationService notifications;

    public ReservationConfirmedRule(NotificationService notifications) {
        if (notifications == null) throw new IllegalArgumentException("알림 서비스가 필요합니다.");
        this.notifications = notifications;
    }

    @Override
    public List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now) {
        return notifications.confirmed(before.reservationIds(), after.reservations(), before.readySeats(), now);
    }
}
