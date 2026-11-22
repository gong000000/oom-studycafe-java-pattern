package cse.oom.team14.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MacroCommandTest {
    private static final class Step extends AbstractCommand {
        private final String name;
        private final List<String> trace;
        private final boolean failOnExecute;

        Step(String name, List<String> trace, boolean failOnExecute) {
            this.name = name; this.trace = trace; this.failOnExecute = failOnExecute;
        }
        @Override protected void doExecute() {
            if (failOnExecute) throw new IllegalStateException(name + " 실패");
            trace.add("do " + name);
        }
        @Override protected void doUndo() { trace.add("undo " + name); }
        @Override public String getDescription() { return name; }
    }

    @Test
    void executesInOrderAndUndoesInReverseOrder() {
        List<String> trace = new ArrayList<>();
        MacroCommand macro = new MacroCommand("묶음", List.of(new Step("a", trace, false), new Step("b", trace, false)));

        macro.execute();
        macro.undo();

        assertEquals(List.of("do a", "do b", "undo b", "undo a"), trace);
    }

    @Test
    void aFailingStepRollsBackTheStepsBeforeIt() {
        List<String> trace = new ArrayList<>();
        MacroCommand macro = new MacroCommand("묶음", List.of(
                new Step("a", trace, false), new Step("b", trace, false), new Step("c", trace, true)));

        assertThrows(IllegalStateException.class, macro::execute);

        assertEquals(List.of("do a", "do b", "undo b", "undo a"), trace);
    }

    @Test
    void canBeRedoneThroughTheCommandManager() {
        List<String> trace = new ArrayList<>();
        CommandManager manager = new CommandManager();
        manager.execute(new MacroCommand("묶음", List.of(new Step("a", trace, false), new Step("b", trace, false))));

        manager.undo();
        manager.redo();

        assertEquals(List.of("do a", "do b", "undo b", "undo a", "do a", "do b"), trace);
        assertEquals(1, manager.size());
    }

    @Test
    void commandChainSkipsEmptyOptionalStepsAndBuildsTheRemainingMacro() {
        List<String> trace = new ArrayList<>();
        Command command = CommandChain.create()
                .add(Optional.empty())
                .add(new Step("a", trace, false))
                .add(Optional.of(new Step("b", trace, false)))
                .build("조합");

        command.execute();

        assertEquals(List.of("do a", "do b"), trace);
        assertThrows(IllegalArgumentException.class, () -> CommandChain.create().build("빈 조합"));
    }

    @Test
    void rejectsAnEmptyMacro() {
        assertThrows(IllegalArgumentException.class, () -> new MacroCommand("빈 묶음", List.of()));
    }

    private static final class FailingUndoStep extends AbstractCommand {
        private final String name;
        private final List<String> trace;

        FailingUndoStep(String name, List<String> trace) { this.name = name; this.trace = trace; }
        @Override protected void doExecute() { trace.add("do " + name); }
        @Override protected void doUndo() { throw new IllegalStateException(name + " 되돌리기 실패"); }
        @Override public String getDescription() { return name; }
    }

    @Test
    void undoFailureRestoresAlreadyUndoneLaterPartsSoMacroStaysFullyExecuted() {
        List<String> trace = new ArrayList<>();
        Step a = new Step("A", trace, false);
        FailingUndoStep b = new FailingUndoStep("B", trace);
        Step c = new Step("C", trace, false);
        MacroCommand macro = new MacroCommand("묶음", List.of(a, b, c));
        macro.execute();
        trace.clear();

        assertThrows(IllegalStateException.class, macro::undo);

        assertEquals(List.of("undo C", "do C"), trace);
    }
}
