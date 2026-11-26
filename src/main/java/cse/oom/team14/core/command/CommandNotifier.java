package cse.oom.team14.core.command;

import cse.oom.team14.core.event.ListenerList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** CommandListener에게 실행 결과를 통지한다. */
final class CommandNotifier {
    private static final Logger LOG = Logger.getLogger(CommandNotifier.class.getName());

    private final ListenerList<CommandListener> listeners = new ListenerList<>();

    void add(CommandListener listener) {
        listeners.add(listener);
    }

    void remove(CommandListener listener) {
        listeners.remove(listener);
    }

    void fire(Consumer<CommandListener> event) {
        listeners.fire(event, (listener, failure) ->
                LOG.log(Level.WARNING, "명령 리스너 오류: " + listener.getClass().getSimpleName(), failure));
    }
}
