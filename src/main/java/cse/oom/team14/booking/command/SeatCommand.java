package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.SnapshotCommand;
import cse.oom.team14.seat.model.Seat;

/** 좌석 상태 변경 Command의 공통 스냅샷 골격이다. */
public abstract class SeatCommand extends SnapshotCommand<Seat.SeatMemento> {
    protected final Seat seat;

    protected SeatCommand(Seat seat, String label) {
        super(label);
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
    }

    @Override protected Seat.SeatMemento currentState() { return seat.snapshot(); }
    @Override protected void restoreState(Seat.SeatMemento snapshot) { seat.restore(snapshot); }
    @Override protected String subject() { return seat.getDisplayName(); }
}
