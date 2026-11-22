package cse.oom.team14.core.command;

public record TimeGuardedCommand(Command command, CommandGuard guard) implements Command, RecoveryCommand {
    public TimeGuardedCommand {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
    }

    @Override
    public void validateExecute() {
        command.validateExecute();
        guard.beforeExecute();
    }

    @Override
    public void validateUndo() {
        command.validateUndo();
        guard.beforeUndo();
    }

    @Override
    public void execute() {
        validateExecute();
        Recovery.execute(command);
    }

    @Override
    public void undo() {
        validateUndo();
        Recovery.undo(command);
    }

    @Override public void executeUnchecked() {
        Recovery.execute(command);
    }

    @Override public void undoUnchecked() {
        Recovery.undo(command);
    }

    @Override
    public String getDescription() {
        return command.getDescription();
    }
}
