package cse.oom.team14.core.command;

import cse.oom.team14.core.persistence.CommitGuard;
import cse.oom.team14.core.persistence.CommitHook;
import java.util.Objects;
import java.util.function.Supplier;

public class CommandManager implements CommandBus {
    private final CommandHistory history = new CommandHistory();
    private final CommandNotifier notifier = new CommandNotifier();
    private final CommandTransaction transaction;

    public CommandManager() {
        this(CommitHook.NONE);
    }

    public CommandManager(CommitHook commitHook) {
        this.transaction = new CommandTransaction(history, notifier, Objects.requireNonNull(commitHook));
    }

    public static CommandManager withCommit(Supplier<CommitHook.Pending> beginCommit) {
        if (beginCommit == null) throw new IllegalArgumentException("beginCommit must not be null");
        return new CommandManager(new CommitGuard(beginCommit));
    }

    @Override
    public void addListener(CommandListener listener) {
        notifier.add(listener);
    }

    @Override
    public void removeListener(CommandListener listener) {
        notifier.remove(listener);
    }

    @Override
    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        transaction.execute(command);
    }

    @Override
    public Command undo() {
        return transaction.undo();
    }

    @Override
    public Command redo() {
        return transaction.redo();
    }

    @Override
    public boolean canUndo() { return history.canUndo(); }

    @Override
    public boolean canRedo() { return history.canRedo(); }

    public int size() { return history.size(); }

    @Override
    public void clear() {
        history.clear();
    }
}
