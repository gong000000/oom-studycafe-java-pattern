package cse.oom.team14.core.command;

/** Command 실행만 노출하는 최소 인터페이스다. */
public interface CommandExecutor {
    void execute(Command command);
}
