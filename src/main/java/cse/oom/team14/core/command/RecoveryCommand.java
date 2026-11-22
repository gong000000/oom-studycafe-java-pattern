package cse.oom.team14.core.command;

interface RecoveryCommand {
    void executeUnchecked();

    void undoUnchecked();
}
