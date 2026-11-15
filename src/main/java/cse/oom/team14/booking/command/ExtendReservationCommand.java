package cse.oom.team14.booking.command;

import cse.oom.team14.common.command.AbstractCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;

public final class ExtendReservationCommand extends AbstractCommand {
    private final ReservationBook book;
    private final Reservation before;
    private final Reservation after;

    public ExtendReservationCommand(ReservationBook book, Reservation before, Reservation after) {
        this.book = book;
        this.before = before;
        this.after = after;
    }

    @Override protected void doExecute() { book.replace(before, after); }
    @Override protected void doUndo() { book.replace(after, before); }
    @Override public String getDescription() { return before.seatKey() + " — 이용 시간 연장"; }
}
