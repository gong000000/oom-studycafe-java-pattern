package cse.oom.team14.booking.command;

public interface CommandListener {
    default void onExecuted(Command command) { }
    default void onUndone(Command command) { }
    default void onRedone(Command command) { }
    default void onFailed(CommandAction action, Command command, RuntimeException cause) { }
}
