package cse.oom.team14.common.state;

import java.util.Objects;
import java.util.function.Function;

public final class StatusSnapshot<S, T> implements StateSnapshot<S> {
    private final S state;
    private final T identity;

    private StatusSnapshot(S state, T identity) {
        this.state = state;
        this.identity = identity;
    }

    public static <S, T> StatusSnapshot<S, T> of(S state, Function<S, T> status) {
        if (state == null) throw new IllegalArgumentException("state must not be null");
        if (status == null) throw new IllegalArgumentException("status must not be null");
        return new StatusSnapshot<>(state, status.apply(state));
    }

    @Override
    public S state() {
        return state;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StatusSnapshot<?, ?> snapshot && Objects.equals(snapshot.identity, identity);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(identity);
    }
}
