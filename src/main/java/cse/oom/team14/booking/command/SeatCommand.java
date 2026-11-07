package cse.oom.team14.booking.command;

import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatState;

public abstract class SeatCommand implements Command {
    protected final Seat seat;
    private final String label;
    private SeatState stateBefore;
    private SeatState stateAfter;

    protected SeatCommand(Seat seat, String label) {
        if (seat == null) throw new IllegalArgumentException("seat must not be null");
        this.seat = seat;
        this.label = label;
    }

    
    protected abstract void doExecute();

    @Override
    public final void execute() {
        if (stateBefore != null) {
            throw new IllegalStateException("이미 실행된 명령입니다.");
        }
        SeatState before = seat.getState();
        doExecute();
        this.stateBefore = before;
        this.stateAfter = seat.getState();
    }

    @Override
    public final void undo() {
        if (stateBefore == null) {
            throw new IllegalStateException("실행되지 않았거나 이미 되돌린 명령입니다.");
        }
        if (seat.getState() != stateAfter) {
            throw new IllegalStateException("이후 좌석 상태가 바뀌어 되돌릴 수 없습니다.");
        }
        seat.changeState(stateBefore);
        stateBefore = null;
        stateAfter = null;
    }

    @Override
    public String getDescription() {
        return seat.getDisplayName() + " — " + label;
    }
}
