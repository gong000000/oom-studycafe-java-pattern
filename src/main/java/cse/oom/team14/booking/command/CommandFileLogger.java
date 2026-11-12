package cse.oom.team14.booking.command;

import cse.oom.team14.common.CommandLogStore;
import java.io.IOException;

public final class CommandFileLogger implements CommandListener {
    private final CommandLogStore store;

    public CommandFileLogger(CommandLogStore store) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        this.store = store;
    }

    @Override public void onExecuted(Command command) { write("EXECUTE | " + command.getDescription()); }
    @Override public void onUndone(Command command)   { write("UNDO | " + command.getDescription()); }
    @Override public void onRedone(Command command)   { write("REDO | " + command.getDescription()); }

    @Override
    public void onFailed(CommandAction action, Command command, RuntimeException cause) {
        write(action.name() + " FAILED | " + command.getDescription() + " | " + cause.getMessage());
    }

    private void write(String line) {
        try {
            store.appendCommandLog(line);
        } catch (IOException e) {
            System.err.println("명령 이력 저장 실패: " + e.getMessage());
        }
    }
}
