package cse.oom.team14.core.command;

/** Command 실행과 이력·Undo·Redo를 제공하는 Invoker 계약이다. */
public interface CommandBus extends CommandExecutor {
    Command undo();

    Command redo();

    boolean canUndo();

    boolean canRedo();

    void clear();

    void addListener(CommandListener listener);

    void removeListener(CommandListener listener);
}
