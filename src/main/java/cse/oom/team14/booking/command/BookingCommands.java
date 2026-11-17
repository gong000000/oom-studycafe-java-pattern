package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import java.util.List;
import java.util.Optional;

public final class BookingCommands {
    private BookingCommands() { }

    public static Command reserve(Seat seat, ReservationBook book, Reservation reservation, Runnable check) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (check == null) throw new IllegalArgumentException("check must not be null");
        String description = seat.getDisplayName() + " — 예약 (" + reservation.memberId() + ", "
                + reservation.charge().feeWon() + "원, " + reservation.charge().policyName() + ")";
        Command reserve = new MacroCommand(description,
                List.of(SeatCommands.reserve(seat), new PutReservationCommand(book, reservation)));
        return new TimeGuardedCommand(reserve, check, () -> { });
    }

    public static Command cancel(Seat seat, ReservationBook book) {
        requireSeat(seat);
        requireBook(book);
        return withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat));
    }

    public static Command cancel(Seat seat, ReservationBook book, Runnable check, Runnable undoCheck) {
        requireSeat(seat);
        requireBook(book);
        requireChecks(check, undoCheck);
        return new TimeGuardedCommand(withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat)),
                check, undoCheck);
    }

    public static Command cancelAsAdmin(Seat seat, ReservationBook book, Optional<Reservation> reservation,
                                        Runnable undoCheck) {
        requireSeat(seat);
        requireBook(book);
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (undoCheck == null) throw new IllegalArgumentException("undoCheck must not be null");
        Command cancel = withRecordRemoval(seat, book, "예약취소", SeatCommands.cancel(seat));
        return reservation.isEmpty() ? cancel : new TimeGuardedCommand(cancel, () -> { }, undoCheck);
    }

    public static Command checkIn(Seat seat) {
        requireSeat(seat);
        return SeatCommands.checkIn(seat);
    }

    public static Command checkIn(Seat seat, Runnable check, Runnable undoCheck) {
        requireSeat(seat);
        requireChecks(check, undoCheck);
        return new TimeGuardedCommand(SeatCommands.checkIn(seat), check, undoCheck);
    }

    public static Command extend(ReservationBook book, Reservation current, Reservation updated,
                                 Runnable check, Runnable undoCheck) {
        requireBook(book);
        if (current == null || updated == null) throw new IllegalArgumentException("reservations must not be null");
        requireChecks(check, undoCheck);
        return new TimeGuardedCommand(new ExtendReservationCommand(book, current, updated), check, undoCheck);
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

    private static void requireChecks(Runnable check, Runnable undoCheck) {
        if (check == null) throw new IllegalArgumentException("check must not be null");
        if (undoCheck == null) throw new IllegalArgumentException("undoCheck must not be null");
    }
}
