package cse.oom.team14.core.state;

/** 스냅샷 저장·복원 계약이다. */
public interface Restorable<S> {
    S snapshot();

    void restore(S snapshot);
}
