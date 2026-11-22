package cse.oom.team14.notification;

import cse.oom.team14.reservation.model.Reservation;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class NotificationService {
    private static final Duration REMINDER_LEAD = Duration.ofMinutes(10);

    private final DateTimeFormatter localTime;

    public NotificationService(ZoneId zone) {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.localTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone);
    }

    public Notification reservationConfirmed(Reservation reservation, Instant now) {
        if (reservation == null) throw new IllegalArgumentException("예약이 필요합니다.");
        return forMember(reservation, NotificationType.RESERVATION_CONFIRMED, now,
                "예약 완료 · " + reservation.seatKey() + " · "
                        + localTime.format(reservation.period().start()) + " ~ "
                        + localTime.format(reservation.period().end()), "");
    }

    public Notification seatReady(Reservation reservation, String preparation, Instant now) {
        if (reservation == null) throw new IllegalArgumentException("예약이 필요합니다.");
        if (preparation == null) throw new IllegalArgumentException("준비 키가 필요합니다.");
        return new Notification(NotificationType.SEAT_READY + ":" + preparation,
                NotificationType.SEAT_READY, Recipient.member(reservation.memberId()), now,
                "좌석 준비 완료 · " + reservation.seatKey() + " · 입실 "
                        + localTime.format(reservation.period().start()) + "부터");
    }

    public Notification checkInAvailable(Reservation reservation, Instant now) {
        if (reservation == null) throw new IllegalArgumentException("예약이 필요합니다.");
        return forMember(reservation, NotificationType.CHECK_IN_AVAILABLE, now,
                "입실 가능 · " + reservation.seatKey(), "");
    }

    public Notification checkOutReminder(Reservation reservation, Instant now) {
        if (reservation == null) throw new IllegalArgumentException("예약이 필요합니다.");
        Instant end = reservation.period().end();
        Duration remaining = Duration.between(now, end);
        long seconds = remaining.toSeconds() + (remaining.getNano() == 0 ? 0 : 1);
        return forMember(reservation, NotificationType.CHECK_OUT_REMINDER, now,
                "퇴실 예정 · " + reservation.seatKey() + " · 남은 시간 "
                        + (seconds / 60) + "분 " + (seconds % 60) + "초", ":" + end);
    }

    public boolean checkOutDue(Instant now, Instant end) {
        if (now == null || end == null) throw new IllegalArgumentException("시각이 필요합니다.");
        return !now.isBefore(end.minus(REMINDER_LEAD));
    }

    private Notification forMember(Reservation reservation, NotificationType type, Instant now,
                                   String message, String suffix) {
        return new Notification(type + ":" + reservation.id() + suffix, type,
                Recipient.member(reservation.memberId()), now, message);
    }
}
