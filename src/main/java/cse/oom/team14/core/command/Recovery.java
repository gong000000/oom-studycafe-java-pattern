package cse.oom.team14.core.command;

final class Recovery {
    private Recovery() { }

    static void execute(Command command) {
        if (command instanceof RecoveryCommand recoverable) {
            recoverable.executeUnchecked();
        } else {
            command.execute();
        }
    }

    static void undo(Command command) {
        if (command instanceof RecoveryCommand recoverable) {
            recoverable.undoUnchecked();
        } else {
            command.undo();
        }
    }
}
