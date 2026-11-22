package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.command.TimeGuardedCommand;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeGuardedCommandTest {
    private static final class RecordingCommand implements Command {
        private int executions;

        @Override public void execute() { executions++; }
        @Override public void undo() { executions--; }
        @Override public String getDescription() { return "기록 명령"; }
    }

    @Test
    void invokerRunsTheGuardWithoutAnyManualCall() {
        CommandManager manager = new CommandManager();
        RecordingCommand target = new RecordingCommand();
        Command guarded = new TimeGuardedCommand(target,
                CommandGuard.of(() -> {
                    throw new IllegalStateException("아직 실행할 수 없습니다.");
                }, () -> { }));

        assertThrows(IllegalStateException.class, () -> manager.execute(guarded));

        assertEquals(0, target.executions);
        assertFalse(manager.canUndo());
    }

    @Test
    void invokerRunsTheUndoGuard() {
        CommandManager manager = new CommandManager();
        RecordingCommand target = new RecordingCommand();
        Command guarded = new TimeGuardedCommand(target,
                CommandGuard.of(() -> { }, () -> {
                    throw new IllegalStateException("아직 되돌릴 수 없습니다.");
                }));
        manager.execute(guarded);

        assertThrows(IllegalStateException.class, manager::undo);

        assertEquals(1, target.executions);
    }

    @Test
    void directExecuteValidatesWithoutManager() {
        RecordingCommand target = new RecordingCommand();
        Command guarded = new TimeGuardedCommand(target,
                CommandGuard.of(() -> {
                    throw new IllegalStateException("아직 실행할 수 없습니다.");
                }, () -> { }));

        assertThrows(IllegalStateException.class, guarded::execute);

        assertEquals(0, target.executions);
    }
}
