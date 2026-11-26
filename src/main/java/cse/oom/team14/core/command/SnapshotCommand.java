package cse.oom.team14.core.command;

import java.util.Objects;

/** 전이 전후 스냅샷을 비교해 안전하게 Undo하는 골격이다. */
public abstract class SnapshotCommand<S> extends AbstractCommand {
    private final String label;
    private S stateBefore;
    private S stateAfter;

    protected SnapshotCommand(String label) {
        this.label = label;
    }

    protected abstract S currentState();

    protected abstract void restoreState(S state);

    protected abstract String subject();

    protected abstract void perform();

    @Override
    protected final void doExecute() {
        S before = currentState();
        perform();
        this.stateBefore = before;
        this.stateAfter = currentState();
    }

    @Override
    protected final void doUndo() {
        if (!Objects.equals(currentState(), stateAfter)) {
            throw new IllegalStateException("이후 상태가 바뀌어 되돌릴 수 없습니다.");
        }
        restoreState(stateBefore);
    }

    @Override
    public final String getDescription() {
        return subject() + " — " + label;
    }
}
