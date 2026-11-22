package cse.oom.team14.core.command;

import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.core.persistence.CommitPhase;
import java.util.function.Consumer;

final class CommandTransaction {
    private final CommandHistory history;
    private final CommandNotifier notifier;
    private final CommitHook commitHook;

    CommandTransaction(CommandHistory history, CommandNotifier notifier, CommitHook commitHook) {
        this.history = history;
        this.notifier = notifier;
        this.commitHook = commitHook;
    }

    void execute(Command command) {
        transact(new Step(CommandAction.EXECUTE, command,
                () -> {
                    command.validateExecute();
                    Recovery.execute(command);
                },
                () -> { },
                () -> Recovery.undo(command),
                () -> history.executed(command),
                listener -> listener.onExecuted(command)));
    }

    Command undo() {
        Command command = history.peekUndo();
        transact(new Step(CommandAction.UNDO, command,
                () -> {
                    command.validateUndo();
                    Recovery.undo(command);
                },
                history::discardUndo,
                () -> Recovery.execute(command),
                () -> history.undoCompleted(command),
                listener -> listener.onUndone(command)));
        return command;
    }

    Command redo() {
        Command command = history.peekRedo();
        transact(new Step(CommandAction.REDO, command,
                () -> {
                    command.validateExecute();
                    Recovery.execute(command);
                },
                history::discardRedo,
                () -> Recovery.undo(command),
                () -> history.redoCompleted(command),
                listener -> listener.onRedone(command)));
        return command;
    }

    private record Step(CommandAction action, Command command, Runnable operation,
                        Runnable onOperationFailure, Runnable rollback, Runnable recordHistory,
                        Consumer<CommandListener> notifyListeners) {
    }

    private void transact(Step step) {
        CommitHook.Pending pending = commitHook.begin();
        perform(step.action(), step.command(), step.operation(), step.onOperationFailure());
        CommitHook.PostCommit publish = save(step.action(), step.command(), pending, step.rollback());
        step.recordHistory().run();
        publish.run();
        notifier.fire(step.notifyListeners());
    }

    private void perform(CommandAction action, Command command, Runnable operation, Runnable onFailure) {
        try {
            operation.run();
        } catch (RuntimeException failure) {
            onFailure.run();
            fail(action, command, failure);
            throw failure;
        }
    }

    private CommitHook.PostCommit save(CommandAction action, Command command, CommitHook.Pending pending,
                                       Runnable rollback) {
        try {
            return commitHook.save(pending, CommitPhase.valueOf(action.name()), rollback);
        } catch (RuntimeException failure) {
            fail(action, command, failure);
            throw failure;
        }
    }

    private void fail(CommandAction action, Command command, RuntimeException failure) {
        notifier.fire(listener -> listener.onFailed(action, command, failure));
    }
}
