package cse.oom.team14.core.persistence;

/** Execute·Undo·Redo 저장 단계를 구분한다. */
public enum CommitPhase {
    EXECUTE,
    UNDO,
    REDO
}
