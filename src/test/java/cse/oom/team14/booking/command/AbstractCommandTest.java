package cse.oom.team14.booking.command;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AbstractCommandTest {
    private static final class Counting extends AbstractCommand {
        int executes;
        int undos;
        boolean failUndo;

        @Override protected void doExecute() { executes++; }
        @Override protected void doUndo() {
            if (failUndo) throw new IllegalStateException("cannot undo");
            undos++;
        }
        @Override public String getDescription() { return "counting"; }
    }

    @Test
    void executeThenUndoRunsEachHookOnce() {
        Counting c = new Counting();
        c.execute();
        c.undo();
        assertEquals(1, c.executes);
        assertEquals(1, c.undos);
    }

    @Test
    void doubleExecuteAndUndoBeforeExecuteAreRejected() {
        Counting c = new Counting();
        assertThrows(IllegalStateException.class, c::undo);
        c.execute();
        assertThrows(IllegalStateException.class, c::execute);
        assertEquals(1, c.executes);
    }

    @Test
    void canBeExecutedAgainAfterUndo() {
        Counting c = new Counting();
        c.execute();
        c.undo();
        c.execute();
        assertEquals(2, c.executes);
    }

    @Test
    void failedUndoKeepsCommandInExecutedState() {
        Counting c = new Counting();
        c.execute();
        c.failUndo = true;
        assertThrows(IllegalStateException.class, c::undo);
        assertThrows(IllegalStateException.class, c::execute);
        c.failUndo = false;
        c.undo();
        assertEquals(1, c.undos);
    }
}
