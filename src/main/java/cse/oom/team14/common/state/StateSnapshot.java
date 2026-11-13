package cse.oom.team14.common.state;

import java.util.Objects;

public final class StateSnapshot<S> {
    private final S state;
    private final Object identity;

    public StateSnapshot(S state, Object identity) {
        if (state == null) throw new IllegalArgumentException("state must not be null");
        if (identity == null) throw new IllegalArgumentException("identity must not be null");
        this.state = state;
        this.identity = identity;
    }

    public S state() {
        return state;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StateSnapshot<?> snapshot && Objects.equals(snapshot.identity, identity);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(identity);
    }
}
