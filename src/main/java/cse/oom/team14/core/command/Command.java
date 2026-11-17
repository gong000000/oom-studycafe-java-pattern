package cse.oom.team14.core.command;

public interface Command {
    void execute();
    void undo();
    default void validateUndo() { }
    default void validateRedo() { }
    String getDescription();
}
