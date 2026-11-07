package cse.oom.team14.booking.command;

public abstract class StateCommand<S> implements Command {
    private final String label;
    private S stateBefore;
    private S stateAfter;

    protected StateCommand(String label) {
        this.label = label;
    }

    
    protected abstract S currentState();

    
    protected abstract void restoreState(S state);

    
    protected abstract String subject();

    
    protected abstract void doExecute();

    @Override
    public final void execute() {
        if (stateBefore != null) {
            throw new IllegalStateException("이미 실행된 명령입니다.");
        }
        S before = currentState();
        doExecute();
        this.stateBefore = before;
        this.stateAfter = currentState();
    }

    @Override
    public final void undo() {
        if (stateBefore == null) {
            throw new IllegalStateException("실행되지 않았거나 이미 되돌린 명령입니다.");
        }
        if (currentState() != stateAfter) {
            throw new IllegalStateException("이후 상태가 바뀌어 되돌릴 수 없습니다.");
        }
        restoreState(stateBefore);
        stateBefore = null;
        stateAfter = null;
    }

    @Override
    public String getDescription() {
        return subject() + " — " + label;
    }
}
