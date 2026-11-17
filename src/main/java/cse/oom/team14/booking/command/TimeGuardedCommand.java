package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;

public record TimeGuardedCommand(Command command, Runnable redoCheck, Runnable undoCheck) implements Command {
    public TimeGuardedCommand {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        if (redoCheck == null) throw new IllegalArgumentException("redoCheck must not be null");
        if (undoCheck == null) throw new IllegalArgumentException("undoCheck must not be null");
    }

    @Override public void validateUndo() {
        command.validateUndo();
        undoCheck.run();
    }
    @Override public void validateRedo() {
        command.validateRedo();
        redoCheck.run();
    }
    @Override public void execute() { command.execute(); }
    @Override public void undo() { command.undo(); }
    @Override public String getDescription() { return command.getDescription(); }
}
