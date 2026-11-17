package cse.oom.team14.core.command;

public interface CommandEvents {
    void addListener(CommandListener listener);
    void removeListener(CommandListener listener);
}
