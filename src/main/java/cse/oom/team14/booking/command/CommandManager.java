package cse.oom.team14.booking.command;

import java.util.ArrayDeque;
import java.util.Deque;

public class CommandManager {
    private final Deque<Command> history = new ArrayDeque<>();

    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        command.execute();
        history.push(command);
    }

    public Command undo() {
        if (history.isEmpty()) {
            throw new IllegalStateException("되돌릴 내역이 없습니다.");
        }
        Command command = history.pop();
        command.undo();
        return command;
    }

    public boolean canUndo() { return !history.isEmpty(); }
    public int size() { return history.size(); }
    public void clear() { history.clear(); }
}
