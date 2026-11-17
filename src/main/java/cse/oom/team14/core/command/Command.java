package cse.oom.team14.core.command;

public interface Command {
    void execute();
    void undo();
    String getDescription();

    default void validateExecute() { }

    default void validateUndo() { }
}
