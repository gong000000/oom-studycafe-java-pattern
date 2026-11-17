package cse.oom.team14.core.command;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MacroValidationTest {
    private static final class ValidatingCommand implements Command {
        private final String name;
        private final List<String> trace;

        ValidatingCommand(String name, List<String> trace) {
            this.name = name;
            this.trace = trace;
        }

        @Override public void execute() { trace.add("execute " + name); }
        @Override public void undo() { trace.add("undo " + name); }
        @Override public void validateUndo() { trace.add("validateUndo " + name); }
        @Override public void validateExecute() { trace.add("validateExecute " + name); }
        @Override public String getDescription() { return name; }
    }

    @Test
    void delegatesValidationToChildrenInTraversalOrder() {
        List<String> trace = new ArrayList<>();
        MacroCommand macro = new MacroCommand("묶음", List.of(
                new ValidatingCommand("a", trace),
                new ValidatingCommand("b", trace)));

        macro.validateExecute();
        macro.validateUndo();

        assertEquals(List.of(
                "validateExecute a", "validateExecute b",
                "validateUndo b", "validateUndo a"), trace);
    }
}
