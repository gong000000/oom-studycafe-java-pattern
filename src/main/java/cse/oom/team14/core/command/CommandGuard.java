package cse.oom.team14.core.command;

/** Command 실행·Undo 전에 시간·소유권 조건을 검사한다. */
public interface CommandGuard {
    CommandGuard NONE = new CommandGuard() { };

    default void beforeExecute() { }

    default void beforeUndo() { }

    static CommandGuard of(Runnable executeCheck, Runnable undoCheck) {
        if (executeCheck == null) throw new IllegalArgumentException("executeCheck must not be null");
        if (undoCheck == null) throw new IllegalArgumentException("undoCheck must not be null");
        return new CommandGuard() {
            @Override public void beforeExecute() { executeCheck.run(); }
            @Override public void beforeUndo() { undoCheck.run(); }
        };
    }
}
