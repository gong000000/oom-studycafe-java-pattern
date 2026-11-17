package cse.oom.team14.core.state;

public interface Restorable<S> {
    S snapshot();

    void restore(S snapshot);
}
