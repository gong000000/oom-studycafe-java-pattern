package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandChain;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.TimeGuardedCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.util.List;
import java.util.Optional;

public final class BookingCommands {
    private BookingCommands() { }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation,
                                  CommandGuard guard, Optional<Command> passUse, Optional<Command> history) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        requireOptional(passUse, "passUse");
        requireOptional(history, "history");
        String description = seat.getDisplayName() + " — 예약 (" + reservation.memberId() + ", "
                + reservation.charge().feeWon() + "원, " + reservation.charge().policyName() + ")";
        Command body = CommandChain.create()
                .add(passUse)
                .add(SeatCommands.reserve(seat))
                .add(new PutReservationCommand(book, reservation))
                .add(history)
                .build(description);
        return new TimeGuardedCommand(body, guard);
    }

    public static Command cancel(Seat seat, ReservationBook book, CommandGuard guard,
                                 Optional<Command> passRestore, Optional<Command> history) {
        requireSeat(seat);
        requireBook(book);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        requireOptional(passRestore, "passRestore");
        requireOptional(history, "history");
        Command body = CommandChain.create()
                .add(passRestore)
                .add(withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)))
                .add(history)
                .build(seat.getDisplayName() + " — 예약취소");
        return new TimeGuardedCommand(body, guard);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        CommandGuard guard, Optional<Command> passRestore,
                                        Optional<Command> history) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        requireOptional(passRestore, "passRestore");
        requireOptional(history, "history");
        Command body = CommandChain.create()
                .add(passRestore)
                .add(withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)))
                .add(history)
                .build(seat.getDisplayName() + " — 예약취소");
        return reservation.isEmpty() ? body : new TimeGuardedCommand(body, guard);
    }

    public static Command checkIn(Seat seat, CommandGuard guard) {
        requireSeat(seat);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        return new TimeGuardedCommand(SeatCommands.checkIn(seat), guard);
    }

    public static Command extend(ReservationBook book, Reservation current, Reservation updated,
                                 CommandGuard guard, Optional<Command> history) {
        requireBook(book);
        if (current == null || updated == null) throw new IllegalArgumentException("reservations must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        requireOptional(history, "history");
        Command body = CommandChain.create()
                .add(new ExtendReservationCommand(book, current, updated))
                .add(history)
                .build("예약 연장");
        return new TimeGuardedCommand(body, guard);
    }

    public static Command goOut(Seat seat) {
        requireSeat(seat);
        return SeatCommands.goOut(seat);
    }

    public static Command back(Seat seat) {
        requireSeat(seat);
        return SeatCommands.back(seat);
    }

    public static Command checkOut(Seat seat, ReservationBook book, Optional<Command> history) {
        requireSeat(seat);
        requireBook(book);
        requireOptional(history, "history");
        return CommandChain.create()
                .add(withRecordRemoval(seat, book, "퇴실", SeatCommands.checkOut(seat)))
                .add(history)
                .build(seat.getDisplayName() + " — 퇴실");
    }

    public static Command clean(Seat seat) {
        requireSeat(seat);
        return SeatCommands.clean(seat);
    }

    public static Command resetSeats(List<Seat> seats, ReservationBook book,
                                     Optional<Command> passRestoreAll) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        requireBook(book);
        requireOptional(passRestoreAll, "passRestoreAll");
        return CommandChain.create()
                .add(SeatCommands.resetAll(seats))
                .add(new ClearReservationsCommand(book))
                .add(passRestoreAll)
                .build("좌석 전체 초기화");
    }

    private static Command withRecordRemoval(Seat seat, ReservationBook book, String label, Command seatCommand) {
        if (book.find(seat.getSeatKey()).isEmpty()) return seatCommand;
        return CommandChain.create()
                .add(seatCommand)
                .add(new RemoveReservationCommand(book, seat.getSeatKey()))
                .build(seat.getDisplayName() + " — " + label);
    }

    private static void requireSeat(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
    }

    private static void requireBook(ReservationBook book) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
    }

    private static void requireOptional(Optional<?> value, String name) {
        if (value == null) throw new IllegalArgumentException(name + " must not be null");
    }
}
