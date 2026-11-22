package cse.oom.team14.option;

public final class UnlimitedDrinkOption extends UsageOptionDecorator {
    public UnlimitedDrinkOption(UsagePrice base) {
        super(base, OrderOption.UNLIMITED_DRINK);
    }
}
