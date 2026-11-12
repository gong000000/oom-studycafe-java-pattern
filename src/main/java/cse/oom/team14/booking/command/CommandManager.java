package cse.oom.team14.booking.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class CommandManager {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final List<CommandListener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(CommandListener listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.add(listener);
    }

    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        try {
            command.execute();
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.EXECUTE, command, e));
            throw e;
        }
        undoStack.push(command);
        redoStack.clear();
        fire(l -> l.onExecuted(command));
    }

    public Command undo() {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("되돌릴 내역이 없습니다.");
        }
        Command command = undoStack.pop();
        try {
            command.undo();
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.UNDO, command, e));
            throw e;
        }
        redoStack.push(command);
        fire(l -> l.onUndone(command));
        return command;
    }

    public Command redo() {
        if (redoStack.isEmpty()) {
            throw new IllegalStateException("다시 실행할 내역이 없습니다.");
        }
        Command command = redoStack.pop();
        try {
            command.execute();
        } catch (RuntimeException e) {
            fire(l -> l.onFailed(CommandAction.REDO, command, e));
            throw e;
        }
        undoStack.push(command);
        fire(l -> l.onRedone(command));
        return command;
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }
    public int size() { return undoStack.size(); }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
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
