package cse.oom.team14.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Optional 단계를 조립해 하나의 Command로 만드는 Builder다. */
public final class CommandChain {
    private final List<Command> steps = new ArrayList<>();

    private CommandChain() { }

    public static CommandChain create() {
        return new CommandChain();
    }

    public CommandChain add(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        steps.add(command);
        return this;
    }

    public CommandChain add(Optional<Command> command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        command.ifPresent(steps::add);
        return this;
    }

    public Command build(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        if (steps.isEmpty()) throw new IllegalArgumentException("실행할 명령이 없습니다.");
        return steps.size() == 1 ? steps.get(0) : new MacroCommand(description, List.copyOf(steps));
    }
}
