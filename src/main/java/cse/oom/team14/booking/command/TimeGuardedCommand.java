package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;

public record TimeGuardedCommand(Command command, CommandGuard guard) implements Command {
    public TimeGuardedCommand {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
    }

    @Override public void validateExecute() {
        command.validateExecute();
        guard.beforeExecute();
    }

    @Override public void validateUndo() {
        command.validateUndo();
        guard.beforeUndo();
    }

    @Override public void execute() { command.execute(); }
    @Override public void undo() { command.undo(); }
    @Override public String getDescription() { return command.getDescription(); }
}
