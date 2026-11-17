package cse.oom.team14.notification;

import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.state.SeatNotice;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class NotificationService {
    private static final Duration REMINDER_LEAD = Duration.ofMinutes(10);

    private final DateTimeFormatter localTime;

    public NotificationService(ZoneId zone) {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.localTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone);
    }

    public List<Notification> confirmed(Set<String> before, List<Reservation> reservations,
            Map<String, String> readySeats, Instant now) {
        List<Notification> candidates = new ArrayList<>();
        for (Reservation reservation : reservations) {
            if (before.contains(reservation.id())) continue;
            candidates.add(forMember(reservation, NotificationType.RESERVATION_CONFIRMED, now,
                    "예약 완료 · " + reservation.seatKey() + " · "
                            + localTime.format(reservation.period().start()) + " ~ "
                            + localTime.format(reservation.period().end()), ""));
            String preparation = readySeats.get(reservation.seatKey());
            if (preparation != null) {
                candidates.add(new Notification(NotificationType.SEAT_READY + ":" + preparation,
                        NotificationType.SEAT_READY, Recipient.member(reservation.memberId()), now,
                        "좌석 준비 완료 · " + reservation.seatKey() + " · 입실 "
                                + localTime.format(reservation.period().start()) + "부터"));
            }
        }
        return candidates;
    }

    public List<Notification> due(List<Reservation> reservations, Map<String, SeatNotice> states,
            Map<String, SeatNotice> statesBefore, Instant now, Predicate<String> exists) {
        List<Notification> due = new ArrayList<>();
        for (Reservation reservation : reservations) {
            Instant start = reservation.period().start();
            Instant end = reservation.period().end();
            if (now.isBefore(start) || !now.isBefore(end)) continue;
            SeatNotice kind = states.get(reservation.seatKey());
            if (kind == null) continue;
            boolean justCheckedIn = kind == SeatNotice.CHECK_OUT_REMINDER
                    && statesBefore.get(reservation.seatKey()) == SeatNotice.CHECK_IN_AVAILABLE;
            if (kind == SeatNotice.CHECK_IN_AVAILABLE || justCheckedIn) {
                Notification notice = forMember(reservation, NotificationType.CHECK_IN_AVAILABLE, now,
                        "입실 가능 · " + reservation.seatKey(), "");
                if (!exists.test(notice.id())) due.add(notice);
            }
            if (kind == SeatNotice.CHECK_OUT_REMINDER && !now.isBefore(end.minus(REMINDER_LEAD))) {
                Duration remaining = Duration.between(now, end);
                long seconds = remaining.toSeconds() + (remaining.getNano() == 0 ? 0 : 1);
                Notification notice = forMember(reservation, NotificationType.CHECK_OUT_REMINDER, now,
                        "퇴실 예정 · " + reservation.seatKey() + " · 남은 시간 "
                                + (seconds / 60) + "분 " + (seconds % 60) + "초", ":" + end);
                if (!exists.test(notice.id())) due.add(notice);
            }
        }
        return due;
    }

    private Notification forMember(Reservation reservation, NotificationType type, Instant now,
                                   String message, String suffix) {
        return new Notification(type + ":" + reservation.id() + suffix, type,
                Recipient.member(reservation.memberId()), now, message);
    }
}
