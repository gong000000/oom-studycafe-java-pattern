package cse.oom.team14.core.command;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class CommandManager implements CommandBus {
    private final CommandHistory history = new CommandHistory();
    private final CommandNotifier notifier = new CommandNotifier();
    private final CommitHook commitHook;

    public CommandManager() {
        this(CommitHook.NONE);
    }

    public CommandManager(CommitHook commitHook) {
        this.commitHook = Objects.requireNonNull(commitHook);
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
        CommitHook.Pending pending = commitHook.begin();
        perform(CommandAction.EXECUTE, command, command::execute, () -> { });
        CommitHook.PostCommit publish = save(CommandAction.EXECUTE, command, pending, command::undo, () -> { });
        history.executed(command);
        fire(listener -> listener.onExecuted(command));
        publish.run();
    }

    @Override
    public Command undo() {
        Command command = history.peekUndo();
        CommitHook.Pending pending = commitHook.begin();
        perform(CommandAction.UNDO, command, () -> {
            command.validateUndo();
            command.undo();
        }, history::discardUndo);
        CommitHook.PostCommit publish = save(CommandAction.UNDO, command, pending, command::execute, () -> { });
        history.undoCompleted(command);
        fire(listener -> listener.onUndone(command));
        publish.run();
        return command;
    }

    @Override
    public Command redo() {
        Command command = history.peekRedo();
        CommitHook.Pending pending = commitHook.begin();
        perform(CommandAction.REDO, command, () -> {
            command.validateRedo();
            command.execute();
        }, history::discardRedo);
        CommitHook.PostCommit publish = save(CommandAction.REDO, command, pending, command::undo, () -> { });
        history.redoCompleted(command);
        fire(listener -> listener.onRedone(command));
        publish.run();
        return command;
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

    private void perform(CommandAction action, Command command, Runnable work, Runnable onFailure) {
        try {
            work.run();
        } catch (RuntimeException failure) {
            onFailure.run();
            fire(listener -> listener.onFailed(action, command, failure));
            throw failure;
        }
    }

    private CommitHook.PostCommit save(CommandAction action, Command command, CommitHook.Pending pending,
                                       Runnable rollback, Runnable onFailure) {
        try {
            return commitHook.save(pending, action, rollback);
        } catch (RuntimeException failure) {
            onFailure.run();
            fire(listener -> listener.onFailed(action, command, failure));
            throw failure;
        }
    }

    private void fire(Consumer<CommandListener> event) {
        notifier.fire(event);
    }
}
