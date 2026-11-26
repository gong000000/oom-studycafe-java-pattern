package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;

/** 예약 기록을 제거하고 Undo 시 복원한다. */
public final class RemoveReservationCommand extends AbstractCommand {
    private final ReservationBook book;
    private final String seatKey;
    private Reservation removed;

    public RemoveReservationCommand(ReservationBook book, String seatKey) {
        if (book == null) throw new IllegalArgumentException("book must not be null");
        if (seatKey == null || seatKey.isBlank()) throw new IllegalArgumentException("seatKey must not be blank");
        this.book = book;
        this.seatKey = seatKey;
    }

    @Override
    protected void doExecute() {
        removed = book.remove(seatKey)
                .orElseThrow(() -> new IllegalStateException("삭제할 예약 기록이 없습니다."));
    }

    @Override protected void doUndo() {
        if (book.find(removed.seatKey()).isPresent()) {
            throw new IllegalStateException("이후 예약 기록이 생겨 되돌릴 수 없습니다.");
        }
        book.put(removed);
    }

    @Override public String getDescription() { return seatKey + " — 예약 기록 삭제"; }
}
