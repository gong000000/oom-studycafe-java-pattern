package cse.oom.team14.core.command;

import cse.oom.team14.core.persistence.CommitPhase;

/** Command 실행·Undo·Redo 동작을 구분한다. */
public enum CommandAction {
    EXECUTE("실행", CommitPhase.EXECUTE),
    UNDO("되돌리기", CommitPhase.UNDO),
    REDO("다시 실행", CommitPhase.REDO);

    private final String label;
    private final CommitPhase phase;

    CommandAction(String label, CommitPhase phase) {
        this.label = label;
        this.phase = phase;
    }

    public String label() {
        return label;
    }

    public CommitPhase phase() {
        return phase;
    }
}
