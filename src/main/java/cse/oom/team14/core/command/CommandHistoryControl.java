package cse.oom.team14.core.command;

public interface CommandHistoryControl {
    Command undo();
    Command redo();
    boolean canUndo();
    boolean canRedo();
    void clear();
}
