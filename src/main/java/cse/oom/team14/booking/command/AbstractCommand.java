package cse.oom.team14.booking.command;

public abstract class AbstractCommand implements Command {
    private boolean executed;

    @Override
    public final void execute() {
        if (executed) throw new IllegalStateException("이미 실행된 명령입니다.");
        doExecute();
        executed = true;
    }

    @Override
    public final void undo() {
        if (!executed) throw new IllegalStateException("실행되지 않았거나 이미 되돌린 명령입니다.");
        doUndo();
        executed = false;
    }

    protected abstract void doExecute();

    protected abstract void doUndo();
}
