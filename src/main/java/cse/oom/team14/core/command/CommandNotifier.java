package cse.oom.team14.core.command;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

final class CommandNotifier {
    private static final Logger LOG = Logger.getLogger(CommandNotifier.class.getName());

    private final List<CommandListener> listeners = new CopyOnWriteArrayList<>();

    void add(CommandListener listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.add(listener);
    }

    void remove(CommandListener listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.remove(listener);
    }

    void fire(Consumer<CommandListener> event) {
        for (CommandListener listener : listeners) {
            try {
                event.accept(listener);
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "명령 리스너 오류: " + listener.getClass().getSimpleName(), ex);
            }
        }
    }
}
