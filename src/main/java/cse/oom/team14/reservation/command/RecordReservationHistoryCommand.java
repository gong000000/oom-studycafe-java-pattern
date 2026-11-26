package cse.oom.team14.reservation.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;

/** 예약 이력 추가·Undo 제거를 처리한다. */
public final class RecordReservationHistoryCommand extends AbstractCommand {
    private final ReservationHistoryBook history;
    private final ReservationHistoryEntry entry;

    public RecordReservationHistoryCommand(ReservationHistoryBook history, ReservationHistoryEntry entry) {
        if (history == null) throw new IllegalArgumentException("예약 이력 저장소가 필요합니다.");
        if (entry == null) throw new IllegalArgumentException("예약 이력이 필요합니다.");
        this.history = history;
        this.entry = entry;
    }

    @Override protected void doExecute() { history.add(entry); }

    @Override protected void doUndo() { history.remove(entry); }

    @Override public String getDescription() { return "예약 이력 기록 — " + entry.action().label(); }
}
