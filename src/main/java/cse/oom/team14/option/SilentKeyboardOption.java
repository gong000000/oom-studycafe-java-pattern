package cse.oom.team14.option;

public final class SilentKeyboardOption extends UsageOptionDecorator {
    public SilentKeyboardOption(UsagePrice base) {
        super(base, OrderOption.SILENT_KEYBOARD);
    }
}
