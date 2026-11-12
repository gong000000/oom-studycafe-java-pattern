package cse.oom.team14.booking;

import cse.oom.team14.booking.command.CancelCommand;
import cse.oom.team14.booking.command.CheckInCommand;
import cse.oom.team14.booking.command.CheckOutCommand;
import cse.oom.team14.booking.command.CleanCommand;
import cse.oom.team14.booking.command.ClearReservationsCommand;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.GoOutCommand;
import cse.oom.team14.booking.command.MacroCommand;
import cse.oom.team14.booking.command.PutReservationCommand;
import cse.oom.team14.booking.command.RemoveReservationCommand;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.booking.command.ResetSeatsCommand;
import cse.oom.team14.booking.command.BackCommand;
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
    private final CommandManager commands;
    private final ReservationBook book;
    private final Clock clock;

    public BookingService(PriceQuoter pricing, CommandManager commands, ReservationBook book, Clock clock) {
        if (pricing == null) throw new IllegalArgumentException("요금 서비스가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 관리자가 필요합니다.");
        if (book == null) throw new IllegalArgumentException("예약 기록 저장소가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        this.pricing = pricing;
        this.commands = commands;
        this.book = book;
        this.clock = clock;
    }

    public TimeRange periodOf(int hours) {
        if (hours <= 0) throw new IllegalArgumentException("이용 시간은 1시간 이상이어야 합니다.");
        Instant start = clock.instant().truncatedTo(ChronoUnit.HOURS);
        return new TimeRange(start, start.plus(hours, ChronoUnit.HOURS));
    }

    public PricingQuote quote(Seat seat, int hours, TicketSelection selection) {
        return pricing.quote(new PricingRequest(periodOf(hours), seat.getSeatKey(), selection));
    }

    public Reservation reserve(String memberId, Seat seat, int hours, TicketSelection selection) {
        TimeRange period = periodOf(hours);
        PricingQuote quote = pricing.quote(new PricingRequest(period, seat.getSeatKey(), selection));
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, quote.charge());
        commands.execute(new MacroCommand(
                seat.getDisplayName() + " — 예약 (" + memberId + ", " + quote.seatFeeWon() + "원, " + quote.policyName() + ")",
                List.of(new ReserveCommand(seat), new PutReservationCommand(book, reservation))));
        return reservation;
    }

    public void cancel(Seat seat) {
        commands.execute(withRecordRemoval(seat, "예약취소", new CancelCommand(seat)));
    }

    public void checkIn(Seat seat) {
        commands.execute(withRecordRemoval(seat, "입실", new CheckInCommand(seat)));
    }

    public void goOut(Seat seat)    { commands.execute(new GoOutCommand(seat)); }
    public void back(Seat seat)     { commands.execute(new BackCommand(seat)); }
    public void checkOut(Seat seat) { commands.execute(new CheckOutCommand(seat)); }
    public void clean(Seat seat)    { commands.execute(new CleanCommand(seat)); }

    public void resetSeats(List<Seat> seats) {
        commands.execute(new MacroCommand("좌석 전체 초기화",
                List.of(new ResetSeatsCommand(seats), new ClearReservationsCommand(book))));
    }

    public Optional<Reservation> find(Seat seat) {
        return book.find(seat.getSeatKey());
    }

    public List<Reservation> reservations() {
        return book.all();
    }

    public void restore(List<Reservation> saved) {
        book.putAll(saved);
    }

    private Command withRecordRemoval(Seat seat, String label, Command seatCommand) {
        if (book.find(seat.getSeatKey()).isEmpty()) {
            return seatCommand;
        }
        return new MacroCommand(seat.getDisplayName() + " — " + label,
                List.of(seatCommand, new RemoveReservationCommand(book, seat.getSeatKey())));
    }
}
