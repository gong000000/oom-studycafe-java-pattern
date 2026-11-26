package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;

/** 예약 기록을 저장하고 Undo 시 제거한다. */
public final class PutReservationCommand extends AbstractCommand {
    private final ReservationBook book;
    private final Reservation reservation;

    public PutReservationCommand(ReservationBook book, Reservation reservation) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        this.book = book;
        this.reservation = reservation;
    }

    @Override protected void doExecute() { book.put(reservation); }

    @Override
    protected void doUndo() {
        if (book.find(reservation.seatKey()).filter(reservation::equals).isEmpty()) {
            throw new IllegalStateException("이후 예약 기록이 바뀌어 되돌릴 수 없습니다.");
        }
        book.remove(reservation.seatKey());
    }

    @Override public String getDescription() { return reservation.seatKey() + " — 예약 기록 저장"; }
}
