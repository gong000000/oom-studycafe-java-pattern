package cse.oom.team14.booking;

import cse.oom.team14.booking.command.BookingCommands;
import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.pricing.PriceQuoter;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRequest;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public final class BookingService {
    private final PriceQuoter pricing;
    private final CommandExecutor commands;
    private final ReservationBook book;
    private final Clock clock;
    private final ReservationPolicy policy;

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock) {
        this(pricing, commands, book, clock, new ReservationPolicy(book, clock));
    }

    public BookingService(PriceQuoter pricing, CommandExecutor commands, ReservationBook book, Clock clock,
                          ReservationPolicy policy) {
        if (pricing == null) throw new IllegalArgumentException("요금 서비스가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (book == null) throw new IllegalArgumentException("예약 기록 저장소가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("예약 정책이 필요합니다.");
        this.pricing = pricing;
        this.commands = commands;
        this.book = book;
        this.clock = clock;
        this.policy = policy;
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
        PricingQuote quote = quote(seat, period, selection);
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, quote.charge());
        policy.requireUnexpired(period);
        commands.execute(BookingCommands.reserve(seat, book, reservation, () -> policy.requireUnexpired(period)));
        return reservation;
    }

    public void cancel(Seat seat) {
        commands.execute(BookingCommands.cancel(seat, book));
    }

    public void cancel(String memberId, Seat seat) {
        Reservation reservation = policy.requireOwned(memberId, seat);
        Runnable check = () -> {
            policy.requireSame(seat, reservation);
            policy.requireBeforeStart(reservation);
        };
        check.run();
        commands.execute(BookingCommands.cancel(seat, book, check,
                () -> policy.requireUnexpired(reservation.period())));
    }

    public void cancelAsAdmin(Seat seat) {
        Optional<Reservation> reservation = find(seat);
        Runnable undoCheck = reservation.isPresent()
                ? () -> policy.requireUnexpired(reservation.get().period()) : () -> { };
        commands.execute(BookingCommands.cancelAsAdmin(seat, book, reservation, undoCheck));
    }

    public void checkIn(Seat seat) {
        commands.execute(BookingCommands.checkIn(seat));
    }

    public void checkIn(String memberId, Seat seat) {
        Reservation reservation = policy.requireOwned(memberId, seat);
        Runnable check = () -> {
            policy.requireSame(seat, reservation);
            policy.requireWithin(reservation);
        };
        check.run();
        commands.execute(BookingCommands.checkIn(seat, check,
                () -> policy.requireUnexpired(reservation.period())));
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
        policy.requireOwned(memberId, seat);
        commands.execute(BookingCommands.checkOut(seat, book));
    }

    public void extend(String memberId, Seat seat, int minutes) {
        extend(seat, policy.requireOwned(memberId, seat), minutes);
    }

    public void extendAsAdmin(Seat seat, int minutes) {
        extend(seat, policy.require(seat), minutes);
    }

    private void extend(Seat seat, Reservation current, int minutes) {
        if (minutes <= 0) throw new IllegalArgumentException("연장 시간은 1분 이상이어야 합니다.");
        Runnable check = () -> policy.requireExtendable(seat, current);
        check.run();
        TimeRange extended = new TimeRange(current.period().start(),
                current.period().end().plus(minutes, ChronoUnit.MINUTES));
        Reservation updated = new Reservation(current.memberId(), current.seatKey(), extended,
                current.charge(), current.id());
        commands.execute(BookingCommands.extend(book, current, updated, check,
                () -> policy.requireUnexpired(current.period())));
    }

    public void goOut(Seat seat)    { commands.execute(BookingCommands.goOut(seat)); }
    public void back(Seat seat)     { commands.execute(BookingCommands.back(seat)); }
    public void checkOut(Seat seat) { commands.execute(BookingCommands.checkOut(seat, book)); }
    public void clean(Seat seat)    { commands.execute(BookingCommands.clean(seat)); }

    public void resetSeats(List<Seat> seats) {
        commands.execute(BookingCommands.resetSeats(seats, book));
    }

    public Optional<Reservation> find(Seat seat) {
        return policy.find(seat);
    }

    public List<Reservation> reservations() {
        return book.all();
    }

    public void restore(List<Reservation> saved) {
        book.putAll(saved);
    }
}
