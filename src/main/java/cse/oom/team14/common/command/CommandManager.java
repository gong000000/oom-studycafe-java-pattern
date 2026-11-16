package cse.oom.team14.common.command;

import cse.oom.team14.common.DataStore.StaleRevisionException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class CommandManager {
    @FunctionalInterface
    public interface PendingCommit {
        Runnable save(CommandAction action);
    }

    public static final class SaveFailure extends IllegalStateException {
        public SaveFailure(Throwable cause) {
            super(cause instanceof StaleRevisionException ? cause.getMessage()
                    : "저장에 실패하여 변경 사항을 취소했습니다.", cause);
        }
    }

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final List<CommandListener> listeners = new CopyOnWriteArrayList<>();
    private final Supplier<PendingCommit> beginCommit;
    private boolean recoveryNeeded;

    public CommandManager() {
        this(() -> action -> () -> { });
    }

    public CommandManager(Supplier<PendingCommit> beginCommit) {
        this.beginCommit = Objects.requireNonNull(beginCommit);
    }

    public void addListener(CommandListener listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.add(listener);
    }

    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        PendingCommit commit = startCommit();
        Runnable publish;
        try {
            command.execute();
            publish = save(commit, CommandAction.EXECUTE, command::undo);
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.EXECUTE, command, e));
            throw e;
        }
        undoStack.push(command);
        redoStack.clear();
        fire(l -> l.onExecuted(command));
        publish.run();
    }

    public Command undo() {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("되돌릴 내역이 없습니다.");
        }
        PendingCommit commit = startCommit();
        Command command = undoStack.peek();
        Runnable publish;
        try {
            command.validateUndo();
            command.undo();
        } catch (RuntimeException e) {
            undoStack.pop();
            fire(l -> l.onFailed(CommandAction.UNDO, command, e));
            throw e;
        }
        try {
            publish = save(commit, CommandAction.UNDO, command::execute);
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.UNDO, command, e));
            throw e;
        }
        undoStack.pop();
        redoStack.push(command);
        fire(l -> l.onUndone(command));
        publish.run();
        return command;
    }

    public Command redo() {
        if (redoStack.isEmpty()) {
            throw new IllegalStateException("다시 실행할 내역이 없습니다.");
        }
        PendingCommit commit = startCommit();
        Command command = redoStack.peek();
        Runnable publish;
        try {
            command.validateRedo();
            command.execute();
        } catch (RuntimeException e) {
            redoStack.pop();
            fire(l -> l.onFailed(CommandAction.REDO, command, e));
            throw e;
        }
        try {
            publish = save(commit, CommandAction.REDO, command::undo);
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.REDO, command, e));
            throw e;
        }
        redoStack.pop();
        undoStack.push(command);
        fire(l -> l.onRedone(command));
        publish.run();
        return command;
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }
    public int size() { return undoStack.size(); }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }

    private PendingCommit startCommit() {
        if (recoveryNeeded) throw new IllegalStateException("앱을 재시작해 저장 상태를 복구하세요.");
        return beginCommit.get();
    }

    private Runnable save(PendingCommit commit, CommandAction action, Runnable rollback) {
        try {
            return commit.save(action);
        } catch (RuntimeException failure) {
            try {
                rollback.run();
            } catch (RuntimeException rollbackFailure) {
                recoveryNeeded = true;
                failure.addSuppressed(rollbackFailure);
                throw new IllegalStateException("변경 복구에 실패했습니다. 앱을 재시작하세요.", failure);
            }
            throw failure;
        }
    }

    private void fire(Consumer<CommandListener> event) {
        for (CommandListener listener : listeners) {
            try {
                event.accept(listener);
            } catch (RuntimeException e) {
                System.err.println("명령 리스너 오류(" + listener.getClass().getSimpleName() + "): " + e);
            }
        }
    }
}
