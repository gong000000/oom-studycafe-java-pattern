package cse.oom.team14.booking;

import cse.oom.team14.booking.command.BookingCommands;
import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.pass.PeriodPass;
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

public final class BookingService {
    private final PriceQuoter pricing;
    private final CommandExecutor commands;
    private final ReservationBook book;
    private final Clock clock;
    private final ReservationPolicy policy;
    private final PeriodPassBook passes;
    private final ReservationLocks locks;
    private final ReservationHistoryBook history;

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock,
                          ReservationPolicy policy) {
        this(pricing, commands, book, clock, policy, new PeriodPassBook());
    }

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock,
                          ReservationPolicy policy, PeriodPassBook passes) {
        this(pricing, commands, book, clock, policy, passes, new ReservationLocks());
    }

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock,
                          ReservationPolicy policy, PeriodPassBook passes, ReservationLocks locks) {
        this(pricing, commands, book, clock, policy, passes, locks, new ReservationHistoryBook());
    }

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
    }

    public TimeRange periodOf(int hours) {
        if (hours <= 0) throw new IllegalArgumentException("이용 시간은 1시간 이상이어야 합니다.");
        Instant start = clock.instant().truncatedTo(ChronoUnit.HOURS);
        return new TimeRange(start, start.plus(hours, ChronoUnit.HOURS));
    }

    public PricingQuote quote(Seat seat, int hours, TicketSelection selection) {
        return quote(seat, periodOf(hours), selection);
    }

    public PricingQuote quote(Seat seat, TimeRange period, TicketSelection selection) {
        return pricing.quote(new PricingRequest(period, seat.getSeatKey(), selection, seat.getSurchargeWon()));
    }

    public PricingQuote quote(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        if (selection instanceof TicketSelection.PeriodPass requested && memberId != null) {
            try {
                passes.requireActive(memberId, requested.weeks(), clock.instant(), period);
                return pricing.quote(new PricingRequest(period, seat.getSeatKey(),
                        new TicketSelection.PassRedemption(),
                        seat.getSurchargeWon()));
            } catch (IllegalStateException ignored) {
                return quote(seat, period, selection);
            }
        }
        return quote(seat, period, selection);
    }

    public Reservation reserve(String memberId, Seat seat, int hours, TicketSelection selection) {
        return createReservation(memberId, seat, periodOf(hours), selection);
    }

    public Reservation reserve(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        Instant now = clock.instant();
        if (period.start().isBefore(now.truncatedTo(ChronoUnit.MINUTES)) || !now.isBefore(period.end())) {
            throw new IllegalStateException("지난 시간은 예약할 수 없습니다.");
        }
        return createReservation(memberId, seat, period, selection);
    }

    private Reservation createReservation(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        return locks.withLock(seat.getSeatKey(), () -> createReservationLocked(memberId, seat, period, selection));
    }

    private Reservation createReservationLocked(String memberId, Seat seat, TimeRange period,
                                                TicketSelection selection) {
        seat.validateReservationMinutes(ChronoUnit.MINUTES.between(period.start(), period.end()));
        CommandGuard guard = policy.forReserve(period);
        if (selection instanceof TicketSelection.PeriodPass requested) {
            PeriodPass pass = passes.requireActive(memberId, requested.weeks(), clock.instant(), period);
            PricingQuote redemption = pricing.quote(new PricingRequest(period, seat.getSeatKey(),
                    new TicketSelection.PassRedemption(),
                    seat.getSurchargeWon()));
            Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, redemption.charge());
            Command passUse = new UsePeriodPassCommand(passes, pass.id(), reservation.id(), clock.instant());
            commands.execute(BookingCommands.reserve(seat, book, reservation, guard,
                    Optional.of(passUse),
                    Optional.of(historyCommand(reservation, ReservationAction.RESERVED))));
            return reservation;
        }
        PricingQuote quote = quote(seat, period, selection);
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, quote.charge());
        commands.execute(BookingCommands.reserve(seat, book, reservation, guard, Optional.empty(),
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

    public void cancel(String memberId, Seat seat) {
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
        Reservation reservation = policy.requireOwned(memberId, seat);
        CommandGuard guard = policy.forCheckIn(seat, reservation);
        commands.execute(BookingCommands.checkIn(seat, guard));
    }

    public void goOut(String memberId, Seat seat) {
        policy.requireOwned(memberId, seat);
        goOut(seat);
    }

    public void back(String memberId, Seat seat) {
        policy.requireOwned(memberId, seat);
        back(seat);
    }

    public void checkOut(String memberId, Seat seat) {
        Reservation reservation = policy.requireOwned(memberId, seat);
        commands.execute(BookingCommands.checkOut(seat, book,
                Optional.of(historyCommand(reservation, ReservationAction.CHECKED_OUT))));
    }

    public void extend(String memberId, Seat seat, int minutes) {
        extend(seat, policy.requireOwned(memberId, seat), minutes);
    }

    public void extendAsAdmin(Seat seat, int minutes) {
        extend(seat, policy.require(seat), minutes);
    }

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
    public void clean(Seat seat)    { commands.execute(BookingCommands.clean(seat)); }

    public void resetSeats(List<Seat> seats) {
        commands.execute(BookingCommands.resetSeats(seats, book,
                Optional.of(new RestoreAllPeriodPassUsagesCommand(passes))));
    }

    public Optional<Reservation> find(Seat seat) {
        return policy.find(seat);
    }

    public List<Reservation> reservations() {
        return book.all();
    }
}
