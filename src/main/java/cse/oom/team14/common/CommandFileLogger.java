package cse.oom.team14.common;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandAction;
import cse.oom.team14.core.command.CommandListener;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Command 실행·Undo·Redo·실패 이력을 파일에 기록한다. */
public final class CommandFileLogger implements CommandListener {
    private static final Logger LOG = Logger.getLogger(CommandFileLogger.class.getName());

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
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "명령 이력 저장 실패", ex);
        }
    }
}
