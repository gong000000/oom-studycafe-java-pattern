package cse.oom.team14.booking;

import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/** 예약 소유권·시간·연장 가능 여부를 검사하는 예약 정책이다. */
public final class ReservationPolicy {
    private final ReservationBook book;
    private final Clock clock;

    public ReservationPolicy(ReservationBook book, Clock clock) {
        if (book == null) throw new IllegalArgumentException("예약 기록 저장소가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        this.book = book;
        this.clock = clock;
    }

    Optional<Reservation> find(Seat seat) {
        return book.find(seat.getSeatKey());
    }

    Reservation require(Seat seat) {
        return find(seat).orElseThrow(() -> new IllegalStateException("해당 좌석의 예약 기록이 없습니다."));
    }

    Reservation requireOwned(String memberId, Seat seat) {
        Reservation reservation = require(seat);
        if (!reservation.memberId().equals(memberId)) {
            throw new IllegalStateException("본인이 예약한 좌석에서만 이용할 수 있습니다.");
        }
        return reservation;
    }

    void requireSame(Seat seat, Reservation expected) {
        if (!expected.equals(require(seat))) {
            throw new IllegalStateException("예약 기록이 변경되었습니다.");
        }
    }

    void requireBeforeStart(Reservation reservation) {
        if (!clock.instant().isBefore(reservation.period().start())) {
            throw new IllegalStateException("예약 시작 시각부터는 취소할 수 없습니다.");
        }
    }

    void requireWithin(Reservation reservation) {
        Instant now = clock.instant();
        if (now.isBefore(reservation.period().start()) || !now.isBefore(reservation.period().end())) {
            throw new IllegalStateException("예약 이용 시간에만 입실할 수 있습니다.");
        }
    }

    void requireExtendable(Seat seat, Reservation reservation) {
        if (!seat.allowsExtension() || !clock.instant().isBefore(reservation.period().end())) {
            throw new IllegalStateException("이용 시간 내 사용 중인 좌석만 연장할 수 있습니다.");
        }
    }

    void requireUnexpired(TimeRange period) {
        if (!clock.instant().isBefore(period.end())) {
            throw new IllegalStateException("종료된 예약은 복원할 수 없습니다.");
        }
    }

    CommandGuard forReserve(TimeRange period) {
        return CommandGuard.of(() -> requireUnexpired(period), () -> { });
    }

    CommandGuard forCancel(Seat seat, Reservation reservation) {
        return CommandGuard.of(() -> {
            requireSame(seat, reservation);
            requireBeforeStart(reservation);
        }, () -> requireUnexpired(reservation.period()));
    }

    CommandGuard forCheckIn(Seat seat, Reservation reservation) {
        return CommandGuard.of(() -> {
            requireSame(seat, reservation);
            requireWithin(reservation);
        }, () -> requireUnexpired(reservation.period()));
    }

    CommandGuard forExtend(Seat seat, Reservation current) {
        return CommandGuard.of(() -> requireExtendable(seat, current),
                () -> requireUnexpired(current.period()));
    }

    CommandGuard forAdminCancel(Optional<Reservation> reservation) {
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        return reservation.map(current -> CommandGuard.of(() -> { }, () -> requireUnexpired(current.period())))
                .orElse(CommandGuard.NONE);
    }
}
