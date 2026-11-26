package cse.oom.team14.core.command;

/** 실행·Undo·설명을 갖는 Command 패턴의 공통 계약이다. */
public interface Command {
    void execute();
    void undo();
    String getDescription();

    default void validateExecute() { }

    default void validateUndo() { }
}
