package cse.oom.team14.core.command;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandValidationTest {
    private static final class ToggleGuarded implements Command {
        private boolean rejectExecute;
        private boolean rejectUndo;
        private int executions;
        private int undos;

        @Override public void execute() { executions++; }
        @Override public void undo() { undos++; }
        @Override public String getDescription() { return "검증 명령"; }

        @Override public void validateExecute() {
            if (rejectExecute) throw new IllegalStateException("실행이 거부되었습니다.");
        }

        @Override public void validateUndo() {
            if (rejectUndo) throw new IllegalStateException("되돌리기가 거부되었습니다.");
        }
    }

    @Test
    void executeValidatesBeforeRunningTheCommand() {
        CommandManager manager = new CommandManager();
        ToggleGuarded command = new ToggleGuarded();
        command.rejectExecute = true;

        assertThrows(IllegalStateException.class, () -> manager.execute(command));

        assertEquals(0, command.executions);
        assertFalse(manager.canUndo());
    }

    @Test
    void redoValidatesBeforeRunningTheCommand() {
        CommandManager manager = new CommandManager();
        ToggleGuarded command = new ToggleGuarded();
        manager.execute(command);
        manager.undo();
        command.rejectExecute = true;

        assertThrows(IllegalStateException.class, manager::redo);

        assertEquals(1, command.executions);
        assertFalse(manager.canRedo());
    }

    @Test
    void undoValidationRunsBeforeUndo() {
        CommandManager manager = new CommandManager();
        ToggleGuarded command = new ToggleGuarded();
        manager.execute(command);
        command.rejectUndo = true;

        assertThrows(IllegalStateException.class, manager::undo);

        assertEquals(0, command.undos);
        assertFalse(manager.canUndo());
    }

    @Test
    void plainCommandsRunWithoutValidation() {
        CommandManager manager = new CommandManager();
        Command plain = new Command() {
            private int executions;
            @Override public void execute() { executions++; }
            @Override public void undo() { executions--; }
            @Override public String getDescription() { return "일반 명령"; }
        };

        manager.execute(plain);

        assertTrue(manager.canUndo());
    }
}
