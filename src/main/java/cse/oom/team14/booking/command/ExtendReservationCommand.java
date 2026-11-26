package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;

/** 예약 시간 변경을 기록한다. */
public final class ExtendReservationCommand extends AbstractCommand {
    private final ReservationBook book;
    private final Reservation before;
    private final Reservation after;

    public ExtendReservationCommand(ReservationBook book, Reservation before, Reservation after) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
        if (before == null) throw new IllegalArgumentException("before must not be null");
        if (after == null) throw new IllegalArgumentException("after must not be null");
        this.book = book;
        this.before = before;
        this.after = after;
    }

    @Override protected void doExecute() { book.replace(before, after); }
    @Override protected void doUndo() { book.replace(after, before); }
    @Override public String getDescription() { return before.seatKey() + " — 이용 시간 연장"; }
}
