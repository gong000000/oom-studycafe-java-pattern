package cse.oom.team14.booking.command;

public interface Command {
    void execute();
    void undo();
    String getDescription();
}
