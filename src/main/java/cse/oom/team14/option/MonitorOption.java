package cse.oom.team14.option;

public final class MonitorOption extends UsageOptionDecorator {
    public MonitorOption(UsagePrice base) {
        super(base, OrderOption.MONITOR);
    }
}
