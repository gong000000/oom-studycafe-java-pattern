package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class BookingCommands {
    private BookingCommands() { }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation, CommandGuard guard) {
        return reserve(seat, book, reservation, guard, null, null);
    }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation,
                                  CommandGuard guard, Command passUse) {
        return reserve(seat, book, reservation, guard, passUse, null);
    }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation,
                                  CommandGuard guard, Command passUse, Command history) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        String description = seat.getDisplayName() + " — 예약 (" + reservation.memberId() + ", "
                + reservation.charge().feeWon() + "원, " + reservation.charge().policyName() + ")";
        List<Command> parts = new ArrayList<>();
        if (passUse != null) parts.add(passUse);
        parts.add(SeatCommands.reserve(seat));
        parts.add(new PutReservationCommand(book, reservation));
        if (history != null) parts.add(history);
        return new TimeGuardedCommand(new MacroCommand(description, parts), guard);
    }

    public static Command cancel(Seat seat, ReservationBook book, CommandGuard guard) {
        return cancel(seat, book, guard, null, null);
    }

    public static Command cancel(Seat seat, ReservationBook book, CommandGuard guard, Command passRestore) {
        return cancel(seat, book, guard, passRestore, null);
    }

    public static Command cancel(Seat seat, ReservationBook book, CommandGuard guard,
                                 Command passRestore, Command history) {
        requireSeat(seat);
        requireBook(book);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        Command cancel = compose(seat.getDisplayName() + " — 예약취소", passRestore,
                withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)), history);
        return new TimeGuardedCommand(cancel, guard);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        CommandGuard guard) {
        return cancelAsAdmin(seat, book, reservation, guard, null, null);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        CommandGuard guard, Command passRestore) {
        return cancelAsAdmin(seat, book, reservation, guard, passRestore, null);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        CommandGuard guard, Command passRestore, Command history) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        Command cancel = compose(seat.getDisplayName() + " — 예약취소", passRestore,
                withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)), history);
        return reservation.isEmpty() ? cancel : new TimeGuardedCommand(cancel, guard);
    }

    public static Command checkIn(Seat seat, CommandGuard guard) {
        requireSeat(seat);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        return new TimeGuardedCommand(SeatCommands.checkIn(seat), guard);
    }

    public static Command extend(ReservationBook book, Reservation current, Reservation updated,
                                 CommandGuard guard) {
        return extend(book, current, updated, guard, null);
    }

    public static Command extend(ReservationBook book, Reservation current, Reservation updated,
                                 CommandGuard guard, Command history) {
        requireBook(book);
        if (current == null || updated == null) throw new IllegalArgumentException("reservations must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        Command command = compose("예약 연장", new ExtendReservationCommand(book, current, updated), history);
        return new TimeGuardedCommand(command, guard);
    }

    public static Command goOut(Seat seat) {
        requireSeat(seat);
        return SeatCommands.goOut(seat);
    }

    public static Command back(Seat seat) {
        requireSeat(seat);
        return SeatCommands.back(seat);
    }

    public static Command checkOut(Seat seat, ReservationBook book) {
        return checkOut(seat, book, null);
    }

    public static Command checkOut(Seat seat, ReservationBook book, Command history) {
        requireSeat(seat);
        requireBook(book);
        Command command = withRecordRemoval(seat, book, "퇴실", SeatCommands.checkOut(seat));
        if (history == null) return command;
        return new MacroCommand(seat.getDisplayName() + " — 퇴실", List.of(command, history));
    }

    public static Command clean(Seat seat) {
        requireSeat(seat);
        return SeatCommands.clean(seat);
    }

    public static Command resetSeats(List<Seat> seats, ReservationBook book) {
        return resetSeats(seats, book, null);
    }

    public static Command resetSeats(List<Seat> seats, ReservationBook book, Command passRestoreAll) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        requireBook(book);
        List<Command> parts = new ArrayList<>();
        parts.add(SeatCommands.resetAll(seats));
        parts.add(new ClearReservationsCommand(book));
        if (passRestoreAll != null) parts.add(passRestoreAll);
        return new MacroCommand("좌석 전체 초기화", parts);
    }

    private static Command withRecordRemoval(Seat seat, ReservationBook book, String label, Command seatCommand) {
        if (book.find(seat.getSeatKey()).isEmpty()) return seatCommand;
        return new MacroCommand(seat.getDisplayName() + " — " + label,
                List.of(seatCommand, new RemoveReservationCommand(book, seat.getSeatKey())));
    }

    private static Command compose(String description, Command... parts) {
        List<Command> list = Arrays.stream(parts).filter(Objects::nonNull).toList();
        if (list.isEmpty()) throw new IllegalArgumentException("parts must not be empty");
        return list.size() == 1 ? list.get(0) : new MacroCommand(description, list);
    }

    private static void requireSeat(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
    }

    private static void requireBook(ReservationBook book) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
    }
}
