package cse.oom.team14.booking;

import cse.oom.team14.booking.command.BackCommand;
import cse.oom.team14.booking.command.CancelCommand;
import cse.oom.team14.booking.command.CheckInCommand;
import cse.oom.team14.booking.command.CheckOutCommand;
import cse.oom.team14.booking.command.CleanCommand;
import cse.oom.team14.booking.command.ClearReservationsCommand;
import cse.oom.team14.booking.command.ExtendReservationCommand;
import cse.oom.team14.booking.command.GoOutCommand;
import cse.oom.team14.booking.command.PutReservationCommand;
import cse.oom.team14.booking.command.RemoveReservationCommand;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.booking.command.ResetSeatsCommand;
import cse.oom.team14.common.command.Command;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.common.command.MacroCommand;
import cse.oom.team14.pricing.PriceQuoter;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRequest;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatStatus;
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
        return quote(seat, periodOf(hours), selection);
    }

    public PricingQuote quote(Seat seat, TimeRange period, TicketSelection selection) {
        return pricing.quote(new PricingRequest(period, seat.getSeatKey(), selection));
    }

    public Reservation reserve(String memberId, Seat seat, int hours, TicketSelection selection) {
        return createReservation(memberId, seat, periodOf(hours), selection, false);
    }

    public Reservation reserve(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        if (period == null) throw new IllegalArgumentException("예약 시간이 필요합니다.");
        Instant now = clock.instant();
        if (period.start().isBefore(now.truncatedTo(ChronoUnit.MINUTES)) || !now.isBefore(period.end())) {
            throw new IllegalStateException("지난 시간은 예약할 수 없습니다.");
        }
        return createReservation(memberId, seat, period, selection, true);
    }

    private Reservation createReservation(String memberId, Seat seat, TimeRange period, TicketSelection selection,
            boolean checkRedoTime) {
        PricingQuote quote = quote(seat, period, selection);
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period, quote.charge());
        Command reserve = new MacroCommand(
                seat.getDisplayName() + " — 예약 (" + memberId + ", " + quote.seatFeeWon() + "원, " + quote.policyName() + ")",
                List.of(new ReserveCommand(seat), new PutReservationCommand(book, reservation)));
        if (checkRedoTime) {
            reserve = new TimeGuard(reserve, () -> requireUnexpired(period), () -> { });
        }
        commands.execute(reserve);
        return reservation;
    }

    public void cancel(Seat seat) {
        commands.execute(withRecordRemoval(seat, "예약취소", new CancelCommand(seat)));
    }

    public void cancel(String memberId, Seat seat) {
        Reservation reservation = requireOwnedReservation(memberId, seat);
        Runnable check = () -> {
            requireSameReservation(seat, reservation);
            if (!clock.instant().isBefore(reservation.period().start())) {
                throw new IllegalStateException("예약 시작 시각부터는 취소할 수 없습니다.");
            }
        };
        check.run();
        commands.execute(new TimeGuard(withRecordRemoval(seat, "예약취소", new CancelCommand(seat)), check,
                () -> requireUnexpired(reservation.period())));
    }

    public void cancelAsAdmin(Seat seat) {
        Optional<Reservation> reservation = find(seat);
        Command cancel = withRecordRemoval(seat, "예약취소", new CancelCommand(seat));
        commands.execute(reservation.isEmpty() ? cancel : new TimeGuard(cancel, () -> { },
                () -> requireUnexpired(reservation.get().period())));
    }

    public void checkIn(Seat seat) {
        commands.execute(withRecordRemoval(seat, "입실", new CheckInCommand(seat)));
    }

    public void checkIn(String memberId, Seat seat) {
        Reservation reservation = requireOwnedReservation(memberId, seat);
        TimeRange period = reservation.period();
        Runnable check = () -> {
            requireSameReservation(seat, reservation);
            Instant now = clock.instant();
            if (now.isBefore(period.start()) || !now.isBefore(period.end())) {
                throw new IllegalStateException("예약 이용 시간에만 입실할 수 있습니다.");
            }
        };
        check.run();
        commands.execute(new TimeGuard(new CheckInCommand(seat), check, () -> requireUnexpired(period)));
    }

    public void goOut(String memberId, Seat seat) {
        requireOwnedReservation(memberId, seat);
        goOut(seat);
    }

    public void back(String memberId, Seat seat) {
        requireOwnedReservation(memberId, seat);
        back(seat);
    }

    public void checkOut(String memberId, Seat seat) {
        requireOwnedReservation(memberId, seat);
        commands.execute(withRecordRemoval(seat, "퇴실", new CheckOutCommand(seat)));
    }

    public void extend(String memberId, Seat seat, int minutes) {
        extend(seat, requireOwnedReservation(memberId, seat), minutes);
    }

    public void extendAsAdmin(Seat seat, int minutes) {
        extend(seat, requireReservation(seat), minutes);
    }

    private void extend(Seat seat, Reservation current, int minutes) {
        if (minutes <= 0) throw new IllegalArgumentException("연장 시간은 1분 이상이어야 합니다.");
        Runnable check = () -> {
            if (seat.getState().status() != SeatStatus.OCCUPIED || !clock.instant().isBefore(current.period().end())) {
                throw new IllegalStateException("이용 시간 내 사용 중인 좌석만 연장할 수 있습니다.");
            }
        };
        check.run();
        TimeRange extended = new TimeRange(current.period().start(), current.period().end().plus(minutes, ChronoUnit.MINUTES));
        Reservation updated = new Reservation(current.memberId(), current.seatKey(), extended, current.charge(), current.id());
        commands.execute(new TimeGuard(new ExtendReservationCommand(book, current, updated), check, () -> { }));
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

    private Reservation requireReservation(Seat seat) {
        return find(seat).orElseThrow(() -> new IllegalStateException("해당 좌석의 예약 기록이 없습니다."));
    }

    private Reservation requireOwnedReservation(String memberId, Seat seat) {
        Reservation reservation = requireReservation(seat);
        if (!reservation.memberId().equals(memberId)) {
            throw new IllegalStateException("본인이 예약한 좌석에서만 이용할 수 있습니다.");
        }
        return reservation;
    }

    private void requireSameReservation(Seat seat, Reservation expected) {
        if (!expected.equals(requireReservation(seat))) {
            throw new IllegalStateException("예약 기록이 변경되었습니다.");
        }
    }

    private void requireUnexpired(TimeRange period) {
        if (!clock.instant().isBefore(period.end())) {
            throw new IllegalStateException("종료된 예약은 복원할 수 없습니다.");
        }
    }

    private Command withRecordRemoval(Seat seat, String label, Command seatCommand) {
        if (book.find(seat.getSeatKey()).isEmpty()) {
            return seatCommand;
        }
        return new MacroCommand(seat.getDisplayName() + " — " + label,
                List.of(seatCommand, new RemoveReservationCommand(book, seat.getSeatKey())));
    }

    private record TimeGuard(Command command, Runnable redoCheck, Runnable undoCheck) implements Command {
        @Override public void validateRedo() { redoCheck.run(); }
        @Override public void validateUndo() { undoCheck.run(); }
        @Override public void execute() { command.execute(); }
        @Override public void undo() { command.undo(); }
        @Override public String getDescription() { return command.getDescription(); }
    }
}
