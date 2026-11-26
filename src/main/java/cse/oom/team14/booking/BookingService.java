package cse.oom.team14.booking;

import cse.oom.team14.booking.command.BookingCommands;
import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pass.command.RestoreAllPeriodPassUsagesCommand;
import cse.oom.team14.pass.command.RestorePeriodPassCommand;
import cse.oom.team14.pass.command.UsePeriodPassCommand;
import cse.oom.team14.pricing.PriceQuoter;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRequest;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.command.RecordReservationHistoryCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 예약·취소·입실·연장·퇴실 흐름을 조정하고 좌석별 락과 Command 실행을 연결한다. */
public final class BookingService {
    private final PriceQuoter pricing;
    private final CommandExecutor commands;
    private final ReservationBook book;
    private final Clock clock;
    private final ReservationPolicy policy;
    private final PeriodPassBook passes;
    private final ReservationLocks locks;
    private final ReservationHistoryBook history;
    private final TicketResolver tickets;

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock,
                          ReservationPolicy policy, PeriodPassBook passes, ReservationLocks locks,
                          ReservationHistoryBook history) {
        if (pricing == null) throw new IllegalArgumentException("요금 서비스가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (book == null) throw new IllegalArgumentException("예약 기록 저장소가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("예약 정책이 필요합니다.");
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (locks == null) throw new IllegalArgumentException("예약 잠금이 필요합니다.");
        if (history == null) throw new IllegalArgumentException("예약 이력 저장소가 필요합니다.");
        this.pricing = pricing;
        this.commands = commands;
        this.book = book;
        this.clock = clock;
        this.policy = policy;
        this.passes = passes;
        this.locks = locks;
        this.history = history;
        this.tickets = new TicketResolver(passes, clock);
    }

/** 현재 시각을 분 단위로 내림해 이용 시간 구간을 만든다. */
    public TimeRange periodOf(int hours) {
        return periodOf(hours, clock.instant());
    }

    private static TimeRange periodOf(int hours, Instant now) {
        if (hours <= 0) throw new IllegalArgumentException("이용 시간은 1시간 이상이어야 합니다.");
        Instant start = now.truncatedTo(ChronoUnit.MINUTES);
        return new TimeRange(start, start.plus(hours, ChronoUnit.HOURS));
    }

    public PricingQuote quote(Seat seat, int hours, TicketSelection selection) {
        return quote(seat, periodOf(hours), selection);
    }

    public PricingQuote quote(Seat seat, TimeRange period, TicketSelection selection) {
        requireSeat(seat);
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        if (selection == null) throw new IllegalArgumentException("이용권이 필요합니다.");
        return pricing.quote(new PricingRequest(period, seat.getSeatKey(), selection, seat.getSurchargeWon()));
    }

    public PricingQuote quote(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        requireMemberId(memberId);
        requireSeat(seat);
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        if (selection == null) throw new IllegalArgumentException("이용권이 필요합니다.");
        TicketResolver.Resolved resolved = tickets.resolveForQuote(memberId, selection, period);
        return pricing.quote(new PricingRequest(period, seat.getSeatKey(),
                resolved.forPricing(), seat.getSurchargeWon()));
    }

/** 현재 시각 기준 기간을 만들고 예약 생성을 위임한다. */
    public Reservation reserve(String memberId, Seat seat, int hours, TicketSelection selection) {
        Instant now = clock.instant();
        return reserve(memberId, seat, periodOf(hours, now), selection, now);
    }

/** 과거 시작 시각을 거부한 뒤 좌석 락 안에서 예약을 생성한다. */
    public Reservation reserve(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        return reserve(memberId, seat, period, selection, clock.instant());
    }

    private Reservation reserve(String memberId, Seat seat, TimeRange period,
                                TicketSelection selection, Instant now) {
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        if (period.start().isBefore(now.truncatedTo(ChronoUnit.MINUTES)) || !now.isBefore(period.end())) {
            throw new IllegalStateException("지난 시간은 예약할 수 없습니다.");
        }
        return createReservation(memberId, seat, period, selection);
    }

    private Reservation createReservation(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        requireMemberId(memberId);
        requireSeat(seat);
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        if (selection == null) throw new IllegalArgumentException("이용권이 필요합니다.");
        return locks.withLock(seat.getSeatKey(), () -> createReservationLocked(memberId, seat, period, selection));
    }

    private Reservation createReservationLocked(String memberId, Seat seat, TimeRange period,
                                                TicketSelection selection) {
        seat.validateReservationMinutes(ChronoUnit.MINUTES.between(period.start(), period.end()));
        CommandGuard guard = policy.forReserve(period);
        TicketResolver.Resolved resolved = tickets.resolveForReserve(memberId, selection, period);
        PricingQuote quote = pricing.quote(new PricingRequest(period, seat.getSeatKey(),
                resolved.forPricing(), seat.getSurchargeWon()));
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, quote.charge());
        Optional<Command> passUse = resolved.redeemedPass()
                .map(pass -> new UsePeriodPassCommand(passes, pass.id(), reservation.id(), clock.instant()));
        commands.execute(BookingCommands.reserve(seat, book, reservation, guard, passUse,
                Optional.of(historyCommand(reservation, ReservationAction.RESERVED))));
        return reservation;
    }

    private Command historyCommand(Reservation reservation, ReservationAction action) {
        ReservationHistoryEntry entry = new ReservationHistoryEntry(UUID.randomUUID().toString(),
                reservation.memberId(), reservation.seatKey(), reservation.period(),
                reservation.seatFeeWon(), reservation.policyName(), action, clock.instant(), reservation.id());
        return new RecordReservationHistoryCommand(history, entry);
    }

    void cancel(Seat seat) {
        commands.execute(BookingCommands.cancel(seat, book, CommandGuard.NONE,
                Optional.empty(), Optional.empty()));
    }

/** 본인 예약만 취소하고 정액권 사용 이력을 복원한다. */
    public void cancel(String memberId, Seat seat) {
        requireMemberId(memberId);
        requireSeat(seat);
        locks.withLock(seat.getSeatKey(), () -> {
            Reservation reservation = policy.requireOwned(memberId, seat);
            CommandGuard guard = policy.forCancel(seat, reservation);
            Optional<Command> passRestore = passes.usageFor(reservation.id())
                    .map(value -> (Command) new RestorePeriodPassCommand(passes, reservation.id()));
            commands.execute(BookingCommands.cancel(seat, book, guard, passRestore,
                    Optional.of(historyCommand(reservation, ReservationAction.CANCELED))));
        });
    }

    public void cancelAsAdmin(Seat seat) {
        requireSeat(seat);
        locks.withLock(seat.getSeatKey(), () -> {
            Optional<Reservation> reservation = find(seat);
            Optional<Command> passRestore = reservation
                    .filter(value -> passes.usageFor(value.id()).isPresent())
                    .map(value -> (Command) new RestorePeriodPassCommand(passes, value.id()));
            Optional<Command> historyEntry = reservation
                    .map(value -> historyCommand(value, ReservationAction.CANCELED));
            commands.execute(BookingCommands.cancelAsAdmin(seat, book, reservation,
                    policy.forAdminCancel(reservation), passRestore, historyEntry));
        });
    }

    void checkIn(Seat seat) {
        commands.execute(BookingCommands.checkIn(seat, CommandGuard.NONE));
    }

    public void checkIn(String memberId, Seat seat) {
        requireMemberId(memberId);
        requireSeat(seat);
        Reservation reservation = policy.requireOwned(memberId, seat);
        CommandGuard guard = policy.forCheckIn(seat, reservation);
        commands.execute(BookingCommands.checkIn(seat, guard));
    }

    public void goOut(String memberId, Seat seat) {
        requireMemberId(memberId);
        requireSeat(seat);
        policy.requireOwned(memberId, seat);
        goOut(seat);
    }

    public void back(String memberId, Seat seat) {
        requireMemberId(memberId);
        requireSeat(seat);
        policy.requireOwned(memberId, seat);
        back(seat);
    }

    public void checkOut(String memberId, Seat seat) {
        requireMemberId(memberId);
        requireSeat(seat);
        Reservation reservation = policy.requireOwned(memberId, seat);
        commands.execute(BookingCommands.checkOut(seat, book,
                Optional.of(historyCommand(reservation, ReservationAction.CHECKED_OUT))));
    }

    public void extend(String memberId, Seat seat, int minutes) {
        requireMemberId(memberId);
        requireSeat(seat);
        extend(seat, policy.requireOwned(memberId, seat), minutes);
    }

    public void extendAsAdmin(Seat seat, int minutes) {
        requireSeat(seat);
        extend(seat, policy.require(seat), minutes);
    }

/** 좌석 시간 한도와 예약 소유권을 확인한 뒤 이용 시간을 연장한다. */
    private void extend(Seat seat, Reservation current, int minutes) {
        locks.withLock(seat.getSeatKey(), () -> {
            if (minutes <= 0) throw new IllegalArgumentException("연장 시간은 1분 이상이어야 합니다.");
            CommandGuard guard = policy.forExtend(seat, current);
            TimeRange extended = new TimeRange(current.period().start(),
                    current.period().end().plus(minutes, ChronoUnit.MINUTES));
            seat.validateReservationMinutes(ChronoUnit.MINUTES.between(extended.start(), extended.end()));
            Reservation updated = new Reservation(current.memberId(), current.seatKey(), extended,
                    current.charge(), current.id());
            commands.execute(BookingCommands.extend(book, current, updated, guard,
                    Optional.of(historyCommand(updated, ReservationAction.EXTENDED))));
        });
    }

    void goOut(Seat seat)    { commands.execute(BookingCommands.goOut(seat)); }
    void back(Seat seat)     { commands.execute(BookingCommands.back(seat)); }
    void checkOut(Seat seat) {
        Optional<Command> historyEntry = book.find(seat.getSeatKey())
                .map(value -> historyCommand(value, ReservationAction.CHECKED_OUT));
        commands.execute(BookingCommands.checkOut(seat, book, historyEntry));
    }
    public void clean(Seat seat) {
        requireSeat(seat);
        commands.execute(BookingCommands.clean(seat));
    }

    public void resetSeats(List<Seat> seats) {
        if (seats == null || seats.isEmpty()) {
            throw new IllegalArgumentException("초기화할 좌석이 없습니다.");
        }
        commands.execute(BookingCommands.resetSeats(seats, book,
                Optional.of(new RestoreAllPeriodPassUsagesCommand(passes))));
    }

    private static void requireMemberId(String memberId) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("회원 ID가 필요합니다.");
        }
    }

    private static void requireSeat(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("좌석이 필요합니다.");
    }

    public Optional<Reservation> find(Seat seat) {
        requireSeat(seat);
        return policy.find(seat);
    }

    public List<Reservation> reservations() {
        return book.all();
    }
}
