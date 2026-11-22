package cse.oom.team14.core.command;

public abstract class AbstractCommand implements Command, RecoveryCommand {
    private boolean executed;

    @Override
    public final void execute() {
        validateExecute();
        executeUnchecked();
    }

    @Override
    public final void undo() {
        validateUndo();
        undoUnchecked();
    }

    @Override
    public final void executeUnchecked() {
        if (executed) throw new IllegalStateException("이미 실행된 명령입니다.");
        doExecute();
        executed = true;
    }

    @Override
    public final void undoUnchecked() {
        if (!executed) throw new IllegalStateException("실행되지 않았거나 이미 되돌린 명령입니다.");
        doUndo();
        executed = false;
    }

    protected abstract void doExecute();

    protected abstract void doUndo();
}
