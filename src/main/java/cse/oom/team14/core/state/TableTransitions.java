package cse.oom.team14.core.state;

import java.util.Map;
import java.util.function.Supplier;

public final class TableTransitions {
    private TableTransitions() { }

    public static <O extends StateOperation, S> S next(Map<O, Supplier<S>> transitions, O operation,
                                                       String stateLabel) {
        if (transitions == null) throw new IllegalArgumentException("transitions must not be null");
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        Supplier<S> next = transitions.get(operation);
        if (next == null) throw IllegalTransition.of(stateLabel, operation.label());
        return next.get();
    }

    public static <O extends StateOperation> boolean allows(Map<O, ?> transitions, O operation) {
        if (transitions == null) throw new IllegalArgumentException("transitions must not be null");
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        return transitions.containsKey(operation);
    }
}
