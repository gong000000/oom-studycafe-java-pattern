package cse.oom.team14.notification;

import cse.oom.team14.seat.state.SeatNotice;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 예약 시작·종료 시점의 알림 후보를 만든다. */
public final class DueNotificationRule implements NotificationRule {
    private static final Duration REMINDER_LEAD = Duration.ofMinutes(10);

    private final NotificationService notifications;

    public DueNotificationRule(NotificationService notifications) {
        if (notifications == null) throw new IllegalArgumentException("알림 서비스가 필요합니다.");
        this.notifications = notifications;
    }

    @Override
    public List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now) {
        List<Notification> due = new ArrayList<>();
        for (var reservation : after.reservations()) {
            Instant start = reservation.period().start();
            Instant end = reservation.period().end();
            if (now.isBefore(start) || !now.isBefore(end)) continue;
            var kind = after.states().get(reservation.seatKey());
            if (kind == null) continue;
            boolean justCheckedIn = kind == SeatNotice.CHECK_OUT_REMINDER
                    && before.states().get(reservation.seatKey()) == SeatNotice.CHECK_IN_AVAILABLE;
            if (kind == SeatNotice.CHECK_IN_AVAILABLE || justCheckedIn) {
                Notification notice = notifications.checkInAvailable(reservation, now);
                if (!after.notificationExists().test(notice.id())) due.add(notice);
            }
            if (kind == SeatNotice.CHECK_OUT_REMINDER && checkOutDue(now, end)) {
                Notification notice = notifications.checkOutReminder(reservation, now);
                if (!after.notificationExists().test(notice.id())) due.add(notice);
            }
        }
        return due;
    }

    private static boolean checkOutDue(Instant now, Instant end) {
        return !now.isBefore(end.minus(REMINDER_LEAD));
    }
}
