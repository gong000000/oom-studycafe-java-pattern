package cse.oom.team14.core.command;

public interface CommandBus extends CommandExecutor {
    Command undo();

    Command redo();

    boolean canUndo();

    boolean canRedo();

    void clear();

    void addListener(CommandListener listener);

    void removeListener(CommandListener listener);
}
