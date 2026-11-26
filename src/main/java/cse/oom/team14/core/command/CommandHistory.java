package cse.oom.team14.core.command;

import java.util.ArrayDeque;
import java.util.Deque;

/** Undo/Redo 스택을 관리한다. */
final class CommandHistory {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    void executed(Command command) {
        undoStack.push(command);
        redoStack.clear();
    }

    Command peekUndo() {
        if (undoStack.isEmpty()) throw new IllegalStateException("되돌릴 내역이 없습니다.");
        return undoStack.peek();
    }

    Command peekRedo() {
        if (redoStack.isEmpty()) throw new IllegalStateException("다시 실행할 내역이 없습니다.");
        return redoStack.peek();
    }

    void undoCompleted(Command command) {
        undoStack.pop();
        redoStack.push(command);
    }

    void redoCompleted(Command command) {
        redoStack.pop();
        undoStack.push(command);
    }

    void discardUndo() {
        undoStack.pop();
    }

    void discardRedo() {
        redoStack.pop();
    }

    boolean canUndo() { return !undoStack.isEmpty(); }
    boolean canRedo() { return !redoStack.isEmpty(); }
    int size() { return undoStack.size(); }

    void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
