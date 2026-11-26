package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import java.util.List;

/** 전체 예약 기록을 비우고 Undo 시 복원한다. */
public final class ClearReservationsCommand extends AbstractCommand {
    private final ReservationBook book;
    private List<Reservation> removed = List.of();

    public ClearReservationsCommand(ReservationBook book) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
        this.book = book;
    }

    @Override protected void doExecute() { removed = book.clear(); }

    @Override protected void doUndo() { book.putAll(removed); }

    @Override public String getDescription() { return "예약 기록 전체 삭제"; }
}
