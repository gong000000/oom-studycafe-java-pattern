package cse.oom.team14.core.command;

public interface Command {
    void execute();
    void undo();
    String getDescription();

    default void validateExecute() { }

    default void validateUndo() { }

    default void executeForRecovery() { execute(); }

    default void undoForRecovery() { undo(); }
}
