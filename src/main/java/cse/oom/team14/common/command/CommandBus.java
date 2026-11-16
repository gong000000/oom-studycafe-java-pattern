package cse.oom.team14.common.command;

public interface CommandBus {
    void execute(Command command);
    Command undo();
    Command redo();
    boolean canUndo();
    boolean canRedo();
    void clear();
    void addListener(CommandListener listener);
    void removeListener(CommandListener listener);
}
