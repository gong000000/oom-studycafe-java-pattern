package cse.oom.team14.core.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 리스너 목록을 순회하며 예외를 격리하는 이벤트 유틸이다. */
public final class ListenerList<L> {
    private final List<L> listeners = new CopyOnWriteArrayList<>();

    public void add(L listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.add(listener);
    }

    public void remove(L listener) {
        if (listener == null) throw new IllegalArgumentException("listener must not be null");
        listeners.remove(listener);
    }

    public int fire(Consumer<L> event, BiConsumer<L, RuntimeException> onFailure) {
        return fire(listener -> true, event, onFailure);
    }

    public int fire(Predicate<L> filter, Consumer<L> event, BiConsumer<L, RuntimeException> onFailure) {
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(onFailure, "onFailure");
        int matched = 0;
        for (L listener : listeners) {
            if (!filter.test(listener)) continue;
            matched++;
            try {
                event.accept(listener);
            } catch (RuntimeException ex) {
                onFailure.accept(listener, ex);
            }
        }
        return matched;
    }
}
