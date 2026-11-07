package cse.oom.team14.booking.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

public class CommandManager {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final Consumer<String> logSink;

    public CommandManager() {
        this(line -> { });
    }

    public CommandManager(Consumer<String> logSink) {
        this.logSink = (logSink != null) ? logSink : line -> { };
    }

    
    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        try {
            command.execute();
        } catch (RuntimeException e) {
            logFailure("EXECUTE", command, e);
            throw e;
        }
        undoStack.push(command);
        redoStack.clear();
        log("EXECUTE", command);
    }

    
    public Command undo() {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("되돌릴 내역이 없습니다.");
        }
        Command command = undoStack.pop();
        try {
            command.undo();
        } catch (RuntimeException e) {
            logFailure("UNDO", command, e);
            throw e;
        }
        redoStack.push(command);
        log("UNDO", command);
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
            logFailure("REDO", command, e);
            throw e;
        }
        undoStack.push(command);
        log("REDO", command);
        return command;
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }
    public int size() { return undoStack.size(); }
    public int redoSize() { return redoStack.size(); }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }

    private void log(String action, Command command) {
        emit(action + " | " + command.getDescription());
    }

    private void logFailure(String action, Command command, RuntimeException e) {
        emit(action + " FAILED | " + command.getDescription() + " | " + e.getMessage());
    }

    
    private void emit(String line) {
        try {
            logSink.accept(line);
        } catch (RuntimeException ignored) {

        }
    }
}
