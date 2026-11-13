package cse.oom.team14.common.command;

public interface Command {
    void execute();
    void undo();
    String getDescription();
}
