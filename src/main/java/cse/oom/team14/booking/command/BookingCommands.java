package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.util.List;
import java.util.Optional;

public final class BookingCommands {
    private BookingCommands() { }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation, CommandGuard guard) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        String description = seat.getDisplayName() + " — 예약 (" + reservation.memberId() + ", "
                + reservation.charge().feeWon() + "원, " + reservation.charge().policyName() + ")";
        Command reserve = new MacroCommand(description,
                List.of(SeatCommands.reserve(seat), new PutReservationCommand(book, reservation)));
        return new TimeGuardedCommand(reserve, guard);
    }

    public static Command cancel(Seat seat, ReservationBook book, CommandGuard guard) {
        requireSeat(seat);
        requireBook(book);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        return new TimeGuardedCommand(withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)), guard);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        CommandGuard guard) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        Command cancel = withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat));
        return reservation.isEmpty() ? cancel : new TimeGuardedCommand(cancel, guard);
    }

    public static Command checkIn(Seat seat, CommandGuard guard) {
        requireSeat(seat);
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        return new TimeGuardedCommand(SeatCommands.checkIn(seat), guard);
    }

    public static Command extend(ReservationBook book, Reservation current, Reservation updated,
                                 CommandGuard guard) {
        requireBook(book);
        if (current == null || updated == null) throw new IllegalArgumentException("reservations must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        return new TimeGuardedCommand(new ExtendReservationCommand(book, current, updated), guard);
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
        requireSeat(seat);
        requireBook(book);
        return withRecordRemoval(seat, book, "퇴실", SeatCommands.checkOut(seat));
    }

    public static Command clean(Seat seat) {
        requireSeat(seat);
        return SeatCommands.clean(seat);
    }

    public static Command resetSeats(List<Seat> seats, ReservationBook book) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        requireBook(book);
        return new MacroCommand("좌석 전체 초기화",
                List.of(SeatCommands.resetAll(seats), new ClearReservationsCommand(book)));
    }

    private static Command withRecordRemoval(Seat seat, ReservationBook book, String label, Command seatCommand) {
        if (book.find(seat.getSeatKey()).isEmpty()) return seatCommand;
        return new MacroCommand(seat.getDisplayName() + " — " + label,
                List.of(seatCommand, new RemoveReservationCommand(book, seat.getSeatKey())));
    }

    private static void requireSeat(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
    }

    private static void requireBook(ReservationBook book) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
    }
}
