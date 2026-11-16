package cse.oom.team14.common.command;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

final class CommandNotifier {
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
            } catch (RuntimeException e) {
                System.err.println("명령 리스너 오류(" + listener.getClass().getSimpleName() + "): " + e);
            }
        }
    }
}
