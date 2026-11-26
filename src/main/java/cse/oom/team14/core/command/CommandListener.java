package cse.oom.team14.core.command;

/** Command 실행 결과를 받는 Observer 계약이다. */
public interface CommandListener {
    default void onExecuted(Command command) { }
    default void onUndone(Command command) { }
    default void onRedone(Command command) { }
    default void onFailed(CommandAction action, Command command, RuntimeException cause) { }
}
